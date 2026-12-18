package com.kleague.sync;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.kleague.client.ApiFootballClient;
import com.kleague.client.ApiFootballException;
import com.kleague.client.dto.FixtureResponse;
import com.kleague.client.dto.StandingsResponse;
import com.kleague.client.dto.TeamRef;
import com.kleague.domain.Match;
import com.kleague.domain.MatchStatus;
import com.kleague.domain.Standing;
import com.kleague.domain.SyncLog;
import com.kleague.domain.SyncType;
import com.kleague.repository.MatchRepository;
import com.kleague.repository.StandingRepository;
import com.kleague.repository.SyncLogRepository;
import com.kleague.repository.TeamRepository;

/**
 * 외부 API만 가짜(mock)로 바꾸고, 저장은 실제 H2 DB에 해서 확인하는 통합 테스트.
 */
@SpringBootTest
class SyncServiceTest {

    @Autowired SyncService syncService;
    @Autowired TeamRepository teamRepository;
    @Autowired MatchRepository matchRepository;
    @Autowired StandingRepository standingRepository;
    @Autowired SyncLogRepository syncLogRepository;
    @Autowired Clock clock;

    @MockitoBean ApiFootballClient apiFootballClient;

    private static final TeamRef SEOUL = new TeamRef(1L, "FC Seoul", "seoul.png");
    private static final TeamRef ULSAN = new TeamRef(2L, "Ulsan HD", "ulsan.png");

    @AfterEach
    void tearDown() {
        standingRepository.deleteAll();
        matchRepository.deleteAll();
        syncLogRepository.deleteAll();
        teamRepository.deleteAll();
    }

    @Test
    void 경기를_두_번_동기화해도_중복_없이_결과가_갱신된다() {
        // 1차: 경기 전
        given(apiFootballClient.fetchFixtures(anyInt()))
                .willReturn(List.of(fixture(1001L, "NS", null, null)));
        SyncLog first = syncService.syncMatches();

        // 2차: 경기 종료, 서울 2:1 승
        given(apiFootballClient.fetchFixtures(anyInt()))
                .willReturn(List.of(fixture(1001L, "FT", 2, 1)));
        SyncLog second = syncService.syncMatches();

        assertThat(first.getSuccess()).isTrue();
        assertThat(second.getSuccess()).isTrue();
        assertThat(teamRepository.count()).isEqualTo(2);

        List<Match> matches = matchRepository.findAll();
        assertThat(matches).hasSize(1);
        Match match = matches.get(0);
        assertThat(match.getStatus()).isEqualTo(MatchStatus.FINISHED);
        assertThat(match.getHomeScore()).isEqualTo(2);
        assertThat(match.getAwayScore()).isEqualTo(1);
        // UTC 05:00 → 한국 시간 14:00
        assertThat(match.getKickoffAt()).isEqualTo(LocalDateTime.of(2026, 3, 1, 14, 0));
    }

    @Test
    void 순위를_동기화한다() {
        given(apiFootballClient.fetchStandings(anyInt())).willReturn(List.of(standings()));

        SyncLog result = syncService.syncStandings();

        assertThat(result.getSuccess()).isTrue();
        List<Standing> standings = standingRepository.findAllBySeasonWithTeam(2026);
        assertThat(standings).hasSize(2);
        assertThat(standings.get(0).getTeam().getName()).isEqualTo("FC Seoul");
        assertThat(standings.get(0).getPoints()).isEqualTo(70);
        assertThat(standings.get(0).getGoalDifference()).isEqualTo(30);
    }

    @Test
    void API_호출이_실패해도_실패_기록과_요청_횟수가_남는다() {
        given(apiFootballClient.fetchTeams(anyInt())).willThrow(new ApiFootballException("요청 한도 초과"));

        SyncLog result = syncService.syncTeams();

        assertThat(result.getSuccess()).isFalse();
        assertThat(result.getRequestCount()).isEqualTo(1);
        assertThat(result.getErrorMessage()).contains("요청 한도 초과");
        assertThat(syncLogRepository.count()).isEqualTo(1);
    }

    @Test
    void 오늘_요청_한도를_다_쓰면_API를_호출하지_않는다() {
        SyncLog used = SyncLog.start(SyncType.MATCHES, LocalDateTime.now(clock));
        for (int i = 0; i < 100; i++) {
            used.addRequest();
        }
        syncLogRepository.save(used);

        SyncLog result = syncService.syncTeams();

        assertThat(result.getSuccess()).isFalse();
        assertThat(result.getRequestCount()).isZero();
        verifyNoInteractions(apiFootballClient);
    }

    // ----- 테스트 데이터 -----

    private static FixtureResponse fixture(Long id, String status, Integer homeGoals, Integer awayGoals) {
        return new FixtureResponse(
                new FixtureResponse.Fixture(id, "2026-03-01T05:00:00+00:00",
                        new FixtureResponse.Status(status, null, null),
                        new FixtureResponse.Venue("서울월드컵경기장", "Seoul")),
                new FixtureResponse.League(292L, 2026, "Regular Season - 1"),
                new FixtureResponse.Teams(SEOUL, ULSAN),
                new FixtureResponse.Goals(homeGoals, awayGoals));
    }

    private static StandingsResponse standings() {
        var seoul = new StandingsResponse.Row(1, SEOUL, 70, "K League 1", "WWDWL",
                new StandingsResponse.Stats(38, 21, 7, 10, new StandingsResponse.Goals(60, 30)));
        var ulsan = new StandingsResponse.Row(2, ULSAN, 65, "K League 1", "WLWWD",
                new StandingsResponse.Stats(38, 19, 8, 11, new StandingsResponse.Goals(55, 40)));
        return new StandingsResponse(
                new StandingsResponse.LeagueStandings(292L, 2026, List.of(List.of(seoul, ulsan))));
    }
}
