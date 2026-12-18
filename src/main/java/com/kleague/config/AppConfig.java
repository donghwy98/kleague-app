package com.kleague.config;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AppConfig {

    public static final ZoneId KST = ZoneId.of("Asia/Seoul");

    /** 현재 시각을 Clock으로 주입받으면 테스트에서 시간을 고정할 수 있어요. */
    @Bean
    public Clock clock() {
        return Clock.system(KST);
    }
}
