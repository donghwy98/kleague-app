package com.kleague.api.dto;

public record RankingResponse(
        int rank,
        Long userId,
        String nickname,
        long totalPoints,
        long predictionCount
) {
}
