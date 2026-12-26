package com.kleague.api.dto;

import com.kleague.domain.Prediction;

import java.time.LocalDateTime;

public record PredictionResponse(
        Long id,
        MatchDto match,
        int homeScore,
        int awayScore,
        Integer Points,
        LocalDateTime updatedAt
) {
    public static PredictionResponse from(Prediction prediction) {
        return new PredictionResponse(prediction.getId(), MatchDto.from(prediction.getMatch()),
                prediction.getHomeScore(), prediction.getAwayScore(),
                prediction.getPoints(), prediction.getUpdatedAt());
    }
}
