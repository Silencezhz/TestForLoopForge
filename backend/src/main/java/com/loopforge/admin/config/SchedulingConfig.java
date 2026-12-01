package com.loopforge.admin.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 定时清理任务仅在非测试 Profile 启用，避免影响测试确定性。
 */
@Configuration
@EnableScheduling
@Profile("!test")
public class SchedulingConfig {
}
