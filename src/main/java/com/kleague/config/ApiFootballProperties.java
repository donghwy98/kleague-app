package com.kleague.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "api-football")
public record ApiFootballProperties(
        String baseUrl,
        String apiKey,
        long leagueId,
        int season,
        String timezone
) {
}
