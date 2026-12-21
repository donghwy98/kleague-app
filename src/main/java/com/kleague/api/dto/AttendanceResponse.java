package com.kleague.api.dto;

import java.time.LocalDateTime;

import com.kleague.domain.Attendance;

public record AttendanceResponse(
        Long id,
        MatchDto match,
        String seat,
        String memo,
        LocalDateTime createdAt
) {
    public static AttendanceResponse from(Attendance attendance) {
        return new AttendanceResponse(attendance.getId(), MatchDto.from(attendance.getMatch()),
                attendance.getSeat(), attendance.getMemo(), attendance.getCreatedAt());
    }
}
