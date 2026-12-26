package com.kleague.api.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record PredictionRequest(
        @NotNull @Min(0) @Max(20) Integer homeScore,
        @NotNull @Min(0) @Max(20) Integer awayScore
) {
}
