package com.kleague.api.dto;

import jakarta.validation.constraints.NotNull;

public record FavoriteTeamRequest(@NotNull Long teamId) {
}
