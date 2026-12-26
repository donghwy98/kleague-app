package com.kleague.api;

import com.kleague.api.dto.PageResponse;
import com.kleague.api.dto.PredictionRequest;
import com.kleague.api.dto.PredictionResponse;
import com.kleague.api.dto.RankingResponse;
import com.kleague.common.BadRequestException;
import com.kleague.common.NotFoundException;
import com.kleague.domain.Match;
import com.kleague.domain.MatchStatus;
import com.kleague.domain.Prediction;
import com.kleague.repository.MatchRepository;
import com.kleague.repository.PredictionRepository;
import com.kleague.repository.RankingRow;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PredictionService {

    private static final int RANKING_SIZE = 20;

    private final PredictionRepository predictionRepository;
    private final MatchRepository matchRepository;
    private final UserService userService;
    private final Clock clock;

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

    // 점수가 같으면 같은 등수 (1, 2, 2, 4, ...)
    public List<RankingResponse> getRanking(int season) {
        List<RankingRow> rows = predictionRepository.findRanking(season, PageRequest.of(0, RANKING_SIZE));
        List<RankingResponse> result = new ArrayList<>();
        int rank = 0;
        Long previousPoints = null;
        for (int i = 0; i < rows.size(); i++) {
            RankingRow row = rows.get(i);
            if (!row.getTotalPoints().equals(previousPoints)) {
                rank = i + 1;
                previousPoints = row.getTotalPoints();
            }
            result.add(new RankingResponse(rank, row.getUserId(), row.getNickname(),
                    row.getTotalPoints(), row.getPredictionCount()));
        }
        return result;
    }

    // 끝난 경기의 예측을 채점. 이미 채점한 건 건너뛰어서 여러 번 실행해도 안전
    @Transactional
    public int scoreFinishedMatches() {
        List<Prediction> predictions = predictionRepository.findUnscored(MatchStatus.FINISHED);
        for (Prediction prediction : predictions) {
            Match match = prediction.getMatch();
            prediction.score(match.getHomeScore(), match.getAwayScore());
        }
        return predictions.size();
    }
}
