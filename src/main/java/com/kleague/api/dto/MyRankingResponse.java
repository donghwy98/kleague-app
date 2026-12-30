package com.kleague.api.dto;

// rank가 null이면 아직 채점된 예측이 없는 것
public record MyRankingResponse(Long rank, long totalPoints) {
}
