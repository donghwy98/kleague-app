package com.kleague.api;

import com.kleague.api.dto.*;
import com.kleague.common.BadRequestException;
import com.kleague.common.NotFoundException;
import com.kleague.domain.Match;
import com.kleague.domain.MatchStatus;
import com.kleague.domain.Prediction;
import com.kleague.domain.User;
import com.kleague.ranking.PredictionRankingStore;
import com.kleague.ranking.PredictionsScoredEvent;
import com.kleague.ranking.PredictionsScoredEvent.ScoredPrediction;
import com.kleague.repository.MatchRepository;
import com.kleague.repository.PredictionRepository;
import com.kleague.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PredictionService {

    private static final int RANKING_SIZE = 20;

    private final PredictionRepository predictionRepository;
    private final MatchRepository matchRepository;
    private final UserService userService;
    private final Clock clock;
    private final UserRepository userRepository;
    private final PredictionRankingStore rankingStore;
    private final ApplicationEventPublisher eventPublisher;

    // 처음이면 등록, 이미 있으면 수정 (PUT이라서 같은 요청을 여러 번 보내도 결과가 동일)
    @Transactional
    public PredictionResponse predict(Long userId, Long matchId, PredictionRequest request) {
        Match match = matchRepository.findByIdWithTeams(matchId)
                .orElseThrow(() -> new NotFoundException("경기를 찾을 수 없습니다: " + matchId));

        LocalDateTime now = LocalDateTime.now(clock);
        if (!match.getKickoffAt().isAfter(now)) {
            throw new BadRequestException("경기가 시작된 뒤에는 예측할 수 없습니다.");
        }

        Prediction prediction = predictionRepository.findByUserIdAndMatchId(userId, matchId)
                .map(existing -> {
                    existing.change(request.homeScore(), request.awayScore(), now);
                    return existing;
                })
                .orElseGet(() -> predictionRepository.save(Prediction.create(
                        userService.findUser(userId), match, request.homeScore(), request.awayScore(), now)));
        return PredictionResponse.from(prediction);
    }

    public PageResponse<PredictionResponse> getMine(Long userId, int page, int size) {
        PageRequest pageRequest = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 50));
        return PageResponse.from(predictionRepository.findPageByUserId(userId, pageRequest)
                .map(PredictionResponse::from));
    }

    // Redis에서 상위 20명. Redis가 비어있으면 DB로 채우고, Redis가 고장나면 DB 결과로 대신 응답
    public List<RankingResponse> getRanking(int season) {
        List<PredictionRankingStore.Entry> entries;
        try {
            if (!rankingStore.exists(season)) {
                rebuildRanking(season);
            }
            entries = rankingStore.top(season, RANKING_SIZE);
        } catch (Exception e) {
            log.warn("Redis 랭킹 조회 실패, DB 결과로 대신 응답해요", e);
            entries = loadFromDb(season).stream().limit(RANKING_SIZE).toList();
        }

        Map<Long, String> nicknames = userRepository
                .findAllById(entries.stream().map(PredictionRankingStore.Entry::userId).toList())
                .stream()
                .collect(Collectors.toMap(User::getId, User::getNickname));

        List<RankingResponse> result = new ArrayList<>();
        int rank = 0;
        Long previousPoints = null;
        for(int i = 0; i < entries.size(); i++) {
            PredictionRankingStore.Entry entry = entries.get(i);
            if (!Long.valueOf(entry.points()).equals(previousPoints)) {
                rank = i + 1;
                previousPoints = entry.points();
            }
            result.add(new RankingResponse(rank, entry.userId(),
                    nicknames.getOrDefault(entry.userId(), "(탈퇴한 사용자)"), entry.points()));
        }
        return result;
    }

    public MyRankingResponse getMyRanking(Long userId, int season) {
        if (!rankingStore.exists(season)) {
            rebuildRanking(season);
        }
        return rankingStore.find(season, userId)
                .map(entry -> new MyRankingResponse(rankingStore.rankOf(season, entry.points()), entry.points()))
                .orElse(new MyRankingResponse(null, 0));
    }

    // DB 점수를 기준으로 Redis 랭킹을 다시 생성
    public int rebuildRanking(int season) {
        List<PredictionRankingStore.Entry> entries = loadFromDb(season);
        rankingStore.rebuild(season, entries);
        return entries.size();
    }

    private List<PredictionRankingStore.Entry> loadFromDb(int season) {
        return predictionRepository.findRanking(season).stream()
                .map(row -> new PredictionRankingStore.Entry(row.getUserId(), row.getTotalPoints()))
                .toList();
    }

    // 끝난 경기의 예측을 채점. 커밋 후 Redis 랭킹에 반영
    @Transactional
    public int scoreFinishedMatches() {
        List<Prediction> predictions = predictionRepository.findUnscored(MatchStatus.FINISHED);
        if (predictions.isEmpty()) {
            return 0;
        }
        List<ScoredPrediction> scored = new ArrayList<>();
        for (Prediction prediction : predictions) {
            Match match = prediction.getMatch();
            prediction.score(match.getHomeScore(), match.getAwayScore());
            scored.add(new ScoredPrediction(match.getSeason(), prediction.getUser().getId(), prediction.getPoints()));
        }
        eventPublisher.publishEvent(new PredictionsScoredEvent(scored));
        return predictions.size();
    }
}
