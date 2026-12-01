package com.loopforge.admin.config;

import java.time.Clock;
import java.time.Instant;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/**
 * 测试时钟覆盖：以固定起点注入可变时钟，供锁定到期等场景确定性推进。
 */
@TestConfiguration
public class TestClockConfig {

    public static final Instant START = Instant.parse("2026-01-01T00:00:00Z");

    private final MutableClock mutableClock = new MutableClock(START);

    @Bean
    @Primary
    public Clock testClock() {
        return mutableClock;
    }

    @Bean
    public MutableClock mutableClock() {
        return mutableClock;
    }
}
