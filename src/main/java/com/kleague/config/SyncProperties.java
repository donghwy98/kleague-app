package com.kleague.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "sync")
public record SyncProperties(
        boolean enabled,
        String cron,
        int dailyRequestLimit
) {
}
