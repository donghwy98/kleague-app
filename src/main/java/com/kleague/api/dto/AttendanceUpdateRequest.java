package com.kleague.api.dto;

import jakarta.validation.constraints.Size;

public record AttendanceUpdateRequest(
        @Size(max = 50) String seat,
        @Size(max = 500) String memo
) {
}
