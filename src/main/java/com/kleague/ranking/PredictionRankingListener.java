package com.kleague.ranking;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PredictionRankingListener {
    private final PredictionRankingStore rankingStore;

    public void onScored(PredictionsScoredEvent event) {
        try {
            for (PredictionsScoredEvent.ScoredPrediction p : event.predictions()) {
                rankingStore.addPoints(p.season(), p.userId(), p.points());
            }
        } catch (Exception e) {
            //DB에는 이미 저장됐으니 채점 자체를 실패시키지 않음, 랭킹은 나중에 다시 만들 수 있음
            log.error("Redis 랭킹 반영 실패. POST /admin/predictions/ranking/rebuild 로 다시 맞추세요.");
        }
    }
}
