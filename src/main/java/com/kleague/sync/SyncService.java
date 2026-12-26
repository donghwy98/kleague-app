package com.kleague.sync;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import com.kleague.api.PredictionService;
import com.kleague.config.CacheConfig;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import com.kleague.client.ApiFootballClient;
import com.kleague.client.dto.FixtureResponse;
import com.kleague.client.dto.StandingsResponse;
import com.kleague.client.dto.TeamRef;
import com.kleague.client.dto.TeamResponse;
import com.kleague.config.ApiFootballProperties;
import com.kleague.config.AppConfig;
import com.kleague.config.SyncProperties;
import com.kleague.domain.Match;
import com.kleague.domain.MatchStatus;
import com.kleague.domain.Standing;
import com.kleague.domain.SyncLog;
import com.kleague.domain.SyncType;
import com.kleague.domain.Team;
import com.kleague.repository.MatchRepository;
import com.kleague.repository.StandingRepository;
import com.kleague.repository.SyncLogRepository;
import com.kleague.repository.TeamRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 외부 API 데이터를 우리 DB로 가져오는 서비스.
 *
 * 설계 포인트
 * 1. 외부 API 호출은 트랜잭션 밖에서 해요. 느린 네트워크 호출 동안 DB 커넥션을 잡고 있지 않기 위해서예요.
 * 2. 저장은 TransactionTemplate으로 묶어서, 중간에 실패하면 전부 롤백돼요.
 * 3. SyncLog는 저장 트랜잭션과 별도로 저장해서, 실패해도 실패 기록은 남아요.
 * 4. external_id로 기존 데이터를 찾아 있으면 수정, 없으면 생성(upsert)해서 여러 번 실행해도 중복이 생기지 않아요.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SyncService {

    private final ApiFootballClient apiFootballClient;
    private final TeamRepository teamRepository;
    private final MatchRepository matchRepository;
    private final StandingRepository standingRepository;
    private final SyncLogRepository syncLogRepository;
    private final ApiFootballProperties apiFootballProperties;
    private final SyncProperties syncProperties;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;
    private final PredictionService predictionService;
    private final CacheManager cacheManager;

    /** 팀 → 순위 → 경기 순서로 전체 동기화 (API 요청 3회) */
    public List<SyncLog> syncAll() {
        return List.of(syncTeams(), syncStandings(), syncMatches());
    }

    public SyncLog sync(SyncType type) {
        return switch (type) {
            case TEAMS -> syncTeams();
            case MATCHES -> syncMatches();
            case STANDINGS -> syncStandings();
        };
    }

    public SyncLog syncTeams() {
        int season = apiFootballProperties.season();
        return run(SyncType.TEAMS, () -> {
            List<TeamResponse> items = apiFootballClient.fetchTeams(season);
            Integer saved = transactionTemplate.execute(status -> saveTeams(items));
            // 팀 이름·로고는 순위표와 경기 목록에도 들어 있어서 둘 다 비워요
            clearCache(CacheConfig.STANDINGS);
            clearCache(CacheConfig.MATCHES_BY_DATE);
            return saved;
        });
    }

    public SyncLog syncMatches() {
        int season = apiFootballProperties.season();
        return run(SyncType.MATCHES, () -> {
            List<FixtureResponse> items = apiFootballClient.fetchFixtures(season);
            Integer saved = transactionTemplate.execute(status -> saveMatches(items, season));
            clearCache(CacheConfig.MATCHES_BY_DATE);
            int scored = predictionService.scoreFinishedMatches();
            log.info("[MATCHES] 예측 채점 {}건", scored);
            return saved;
        });
    }

    public SyncLog syncStandings() {
        int season = apiFootballProperties.season();
        return run(SyncType.STANDINGS, () -> {
            List<StandingsResponse> items = apiFootballClient.fetchStandings(season);
            Integer saved = transactionTemplate.execute(status -> saveStandings(items, season));
            clearCache(CacheConfig.STANDINGS);
            return saved;
        });
    }

    // ---------------------------------------------------------------------
    // 실행 + 기록 + 하루 요청 한도 확인
    // ---------------------------------------------------------------------

    private SyncLog run(SyncType type, Supplier<Integer> job) {
        SyncLog syncLog = SyncLog.start(type, now());

        long usedToday = syncLogRepository.sumRequestCountSince(LocalDate.now(clock).atStartOfDay());
        if (usedToday >= syncProperties.dailyRequestLimit()) {
            String message = "오늘 API 요청 한도(" + syncProperties.dailyRequestLimit() + "회)를 다 써서 건너뜀";
            log.warn("[{}] {}", type, message);
            syncLog.fail(message, now());
            return syncLogRepository.save(syncLog);
        }

        // 요청 결과와 상관없이 호출 자체가 한도에서 차감되므로 먼저 기록해요.
        syncLog.addRequest();
        syncLogRepository.save(syncLog);

        try {
            Integer saved = job.get();
            syncLog.succeed(saved == null ? 0 : saved, now());
            log.info("[{}] 동기화 성공: {}건", type, saved);
        } catch (Exception e) {
            syncLog.fail(e.getMessage(), now());
            log.error("[{}] 동기화 실패", type, e);
        }
        return syncLogRepository.save(syncLog);
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }

    // ---------------------------------------------------------------------
    // 저장 로직 (트랜잭션 안에서 실행)
    // ---------------------------------------------------------------------

    private int saveTeams(List<TeamResponse> items) {
        List<Long> externalIds = items.stream().map(item -> item.team().id()).toList();
        Map<Long, Team> existing = findTeamsByExternalId(externalIds);

        for (TeamResponse item : items) {
            TeamResponse.TeamInfo info = item.team();
            String stadium = item.venue() == null ? null : item.venue().name();
            Team team = existing.get(info.id());
            if (team == null) {
                teamRepository.save(Team.create(info.id(), info.name(), info.code(), info.logo(), stadium));
            } else {
                team.update(info.name(), info.code(), info.logo(), stadium);  // 변경 감지로 UPDATE
            }
        }
        return items.size();
    }

    private int saveMatches(List<FixtureResponse> items, int season) {
        // 1) 경기에 등장하는 팀을 한 번에 조회 (경기마다 조회하면 쿼리가 수백 번 나가요)
        List<TeamRef> refs = new ArrayList<>();
        items.forEach(item -> {
            refs.add(item.teams().home());
            refs.add(item.teams().away());
        });
        Map<Long, Team> teams = getOrCreateTeams(refs);

        // 2) 이미 저장된 경기도 한 번에 조회
        List<Long> matchIds = items.stream().map(item -> item.fixture().id()).toList();
        Map<Long, Match> existing = matchRepository.findAllByExternalIdIn(matchIds).stream()
                .collect(Collectors.toMap(Match::getExternalId, Function.identity()));

        for (FixtureResponse item : items) {
            FixtureResponse.Fixture fixture = item.fixture();
            LocalDateTime kickoffAt = toKst(fixture.date());
            MatchStatus status = MatchStatus.fromApiCode(fixture.status() == null ? null : fixture.status().shortCode());
            String round = item.league() == null ? null : item.league().round();
            String stadium = fixture.venue() == null ? null : fixture.venue().name();
            Integer homeScore = item.goals() == null ? null : item.goals().home();
            Integer awayScore = item.goals() == null ? null : item.goals().away();

            Match match = existing.get(fixture.id());
            if (match == null) {
                Team home = teams.get(item.teams().home().id());
                Team away = teams.get(item.teams().away().id());
                matchRepository.save(Match.create(fixture.id(), season, round, home, away,
                        kickoffAt, status, homeScore, awayScore, stadium));
            } else {
                match.update(round, kickoffAt, status, homeScore, awayScore, stadium);
            }
        }
        return items.size();
    }

    private int saveStandings(List<StandingsResponse> items, int season) {
        List<StandingsResponse.Row> rows = items.stream()
                .map(StandingsResponse::league)
                .filter(Objects::nonNull)
                .filter(league -> league.standings() != null)
                .flatMap(league -> league.standings().stream())
                .flatMap(Collection::stream)
                .toList();

        Map<Long, Team> teams = getOrCreateTeams(rows.stream().map(StandingsResponse.Row::team).toList());

        Map<String, Standing> existing = standingRepository.findAllBySeasonWithTeam(season).stream()
                .collect(Collectors.toMap(s -> key(s.getGroupName(), s.getTeam().getExternalId()),
                        Function.identity()));

        LocalDateTime syncedAt = now();
        for (StandingsResponse.Row row : rows) {
            String groupName = row.group() == null ? "기본" : row.group();
            Team team = teams.get(row.team().id());
            StandingsResponse.Stats all = row.all();

            Standing standing = existing.get(key(groupName, team.getExternalId()));
            boolean isNew = standing == null;
            if (isNew) {
                standing = Standing.create(season, groupName, team);
            }
            standing.update(row.rank(), all.played(), all.win(), all.draw(), all.lose(),
                    all.goals().goalsFor(), all.goals().against(), row.points(), row.form(), syncedAt);
            if (isNew) {
                standingRepository.save(standing);
            }
        }
        return rows.size();
    }

    // ---------------------------------------------------------------------
    // 도우미 메서드
    // ---------------------------------------------------------------------

    private Map<Long, Team> findTeamsByExternalId(Collection<Long> externalIds) {
        return teamRepository.findAllByExternalIdIn(externalIds).stream()
                .collect(Collectors.toMap(Team::getExternalId, Function.identity()));
    }

    /** 팀 목록 동기화 전에 경기·순위가 먼저 들어와도 동작하도록, 없는 팀은 간단한 정보로 만들어 둬요. */
    private Map<Long, Team> getOrCreateTeams(List<TeamRef> refs) {
        Map<Long, TeamRef> unique = new HashMap<>();
        refs.forEach(ref -> unique.putIfAbsent(ref.id(), ref));

        Map<Long, Team> teams = new HashMap<>(findTeamsByExternalId(unique.keySet()));
        unique.forEach((externalId, ref) -> {
            Team team = teams.get(externalId);
            if (team == null) {
                teams.put(externalId, teamRepository.save(Team.create(externalId, ref.name(), null, ref.logo(), null)));
            } else {
                team.updateBasic(ref.name(), ref.logo());
            }
        });
        return teams;
    }

    /** "2026-03-01T14:00:00+09:00" 같은 ISO 시간을 한국 시간 LocalDateTime으로 변환 */
    static LocalDateTime toKst(String isoDateTime) {
        return OffsetDateTime.parse(isoDateTime)
                .atZoneSameInstant(AppConfig.KST)
                .toLocalDateTime();
    }

    private static String key(String groupName, Long teamExternalId) {
        return groupName + "#" + teamExternalId;
    }

    private void clearCache(String cacheName) {
        Cache cache = cacheManager.getCache(cacheName);
        if (cache != null) {
            cache.clear();
        }
    }
}
