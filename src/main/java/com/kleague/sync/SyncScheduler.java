package com.kleague.sync;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/** sync.enabled=true 일 때만 등록돼요. 테스트에서는 꺼 둬요. */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "sync", name = "enabled", havingValue = "true")
public class SyncScheduler {

    private final SyncService syncService;

    @Scheduled(cron = "${sync.cron}", zone = "Asia/Seoul")
    public void dailySync() {
        log.info("정기 동기화 시작");
        syncService.syncAll();
    }
}
