package com.kleague.ranking;

import java.util.List;

// 예측 채점이 끝났다는 이벤트
public record PredictionsScoredEvent(List<ScoredPrediction> predictions) {
    public record ScoredPrediction(int season, Long userId, int points) {
    }
}