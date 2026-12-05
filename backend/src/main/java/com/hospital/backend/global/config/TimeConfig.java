package com.hospital.backend.global.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/** 서버 시각은 모두 KST. 테스트는 @Primary Clock으로 고정한다. */
@Configuration
public class TimeConfig {
    @Bean
    Clock clock() {
        return Clock.system(ZoneId.of("Asia/Seoul"));
    }
}
