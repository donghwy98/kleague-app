package com.kleague.sync;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kleague.domain.SyncType;
import com.kleague.repository.SyncLogRepository;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

/**
 * 개발 중에 새벽 5시까지 기다리지 않고 바로 동기화해 보기 위한 API.
 * 2개월차부터 ADMIN 권한이 있어야 호출할 수 있어요. (SecurityConfig 참고)
 */
@Tag(name = "관리자 - 동기화")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/admin/sync")
@RequiredArgsConstructor
public class SyncAdminController {

    private final SyncService syncService;
    private final SyncLogRepository syncLogRepository;

    @Operation(summary = "전체 동기화 (API 요청 3회 사용)")
    @PostMapping
    public List<SyncLogResponse> syncAll() {
        return syncService.syncAll().stream().map(SyncLogResponse::from).toList();
    }

    @Operation(summary = "종류별 동기화 (API 요청 1회 사용)")
    @PostMapping("/{type}")
    public SyncLogResponse sync(@PathVariable SyncType type) {
        return SyncLogResponse.from(syncService.sync(type));
    }

    @Operation(summary = "최근 동기화 기록 20건")
    @GetMapping("/logs")
    public List<SyncLogResponse> logs() {
        return syncLogRepository.findTop20ByOrderByStartedAtDesc().stream().map(SyncLogResponse::from).toList();
    }
}
