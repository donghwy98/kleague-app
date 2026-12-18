package com.kleague.sync;

import java.time.LocalDateTime;

import com.kleague.domain.SyncLog;
import com.kleague.domain.SyncType;

public record SyncLogResponse(
        Long id,
        SyncType type,
        LocalDateTime startedAt,
        LocalDateTime finishedAt,
        Boolean success,
        int requestCount,
        int savedCount,
        String errorMessage
) {
    public static SyncLogResponse from(SyncLog log) {
        return new SyncLogResponse(log.getId(), log.getSyncType(), log.getStartedAt(), log.getFinishedAt(),
                log.getSuccess(), log.getRequestCount(), log.getSavedCount(), log.getErrorMessage());
    }
}
