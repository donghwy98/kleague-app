package com.kleague.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AttendanceCreateRequest(
        @NotNull Long matchId,
        @Size(max = 50) String seat,
        @Size(max = 500) String memo
) {
}
