package com.kleague.api;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.kleague.api.dto.AttendanceCreateRequest;
import com.kleague.api.dto.AttendanceResponse;
import com.kleague.api.dto.AttendanceStatsResponse;
import com.kleague.api.dto.AttendanceUpdateRequest;
import com.kleague.api.dto.PageResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "직관 기록")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/attendances")
@RequiredArgsConstructor
public class AttendanceController {

    private final AttendanceService attendanceService;

    @Operation(summary = "직관 기록 남기기", description = "이미 시작한(또는 끝난) 경기만 기록할 수 있어요.")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AttendanceResponse create(@AuthenticationPrincipal Jwt jwt,
                                     @Valid @RequestBody AttendanceCreateRequest request) {
        return attendanceService.create(userId(jwt), request);
    }

    @Operation(summary = "내 직관 기록 목록", description = "최근 경기 순. page는 0부터 시작")
    @GetMapping
    public PageResponse<AttendanceResponse> getMine(@AuthenticationPrincipal Jwt jwt,
                                                    @RequestParam(defaultValue = "0") int page,
                                                    @RequestParam(defaultValue = "20") int size) {
        return attendanceService.getMyAttendances(userId(jwt), page, size);
    }

    @Operation(summary = "나의 직관 통계", description = "teamId를 생략하면 내 응원팀 기준")
    @GetMapping("/stats")
    public AttendanceStatsResponse stats(@AuthenticationPrincipal Jwt jwt,
                                         @RequestParam(required = false) Long teamId) {
        return attendanceService.getStats(userId(jwt), teamId);
    }

    @Operation(summary = "직관 기록 수정 (좌석, 메모)")
    @PatchMapping("/{attendanceId}")
    public AttendanceResponse update(@AuthenticationPrincipal Jwt jwt,
                                     @PathVariable Long attendanceId,
                                     @Valid @RequestBody AttendanceUpdateRequest request) {
        return attendanceService.update(userId(jwt), attendanceId, request);
    }

    @Operation(summary = "직관 기록 삭제")
    @DeleteMapping("/{attendanceId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long attendanceId) {
        attendanceService.delete(userId(jwt), attendanceId);
    }

    /** 토큰의 subject에 넣어 둔 사용자 id */
    private static Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
