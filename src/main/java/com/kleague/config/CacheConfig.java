package com.kleague.config;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Configuration;

@EnableCaching
@Configuration
public class CacheConfig {
    public static final String STANDINGS = "standings";
    public static final String MATCHES_BY_DATE = "matchesByDate";
}
