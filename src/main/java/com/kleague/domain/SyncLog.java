package com.kleague.domain;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 동기화 실행 기록. 하루 API 요청 횟수를 세는 데도 써요. */
@Entity
@Table(name = "sync_log", indexes = @Index(name = "idx_sync_log_started_at", columnList = "started_at"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SyncLog {

    private static final int MAX_ERROR_LENGTH = 1000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SyncType syncType;

    @Column(name = "started_at", nullable = false)
    private LocalDateTime startedAt;

    private LocalDateTime finishedAt;

    private Boolean success;

    @Column(nullable = false)
    private int requestCount;

    @Column(nullable = false)
    private int savedCount;

    @Column(length = MAX_ERROR_LENGTH)
    private String errorMessage;

    public static SyncLog start(SyncType syncType, LocalDateTime startedAt) {
        SyncLog log = new SyncLog();
        log.syncType = syncType;
        log.startedAt = startedAt;
        return log;
    }

    public void addRequest() {
        this.requestCount++;
    }

    public void succeed(int savedCount, LocalDateTime finishedAt) {
        this.success = true;
        this.savedCount = savedCount;
        this.finishedAt = finishedAt;
    }

    public void fail(String errorMessage, LocalDateTime finishedAt) {
        this.success = false;
        this.finishedAt = finishedAt;
        if (errorMessage != null && errorMessage.length() > MAX_ERROR_LENGTH) {
            errorMessage = errorMessage.substring(0, MAX_ERROR_LENGTH);
        }
        this.errorMessage = errorMessage;
    }
}
