package com.loopforge.admin.auth.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.loopforge.admin.auth.LoginLog;
import com.loopforge.admin.auth.LoginLogRepository;
import com.loopforge.admin.config.AppProperties;

/**
 * 登录审计落库。写入失败不阻断登录结果。
 */
@Service
public class LoginLogService {

    private static final Logger log = LoggerFactory.getLogger(LoginLogService.class);

    private final LoginLogRepository repository;
    private final AppProperties appProperties;
    private final Clock clock;

    public LoginLogService(LoginLogRepository repository, AppProperties appProperties, Clock clock) {
        this.repository = repository;
        this.appProperties = appProperties;
        this.clock = clock;
    }

    public void record(String username, String ip, String userAgent, boolean success, String failReason) {
        try {
            LoginLog entry = new LoginLog();
            entry.setUsername(truncate(username, 64));
            entry.setIp(truncate(ip, 64));
            entry.setUserAgent(truncate(userAgent, 255));
            entry.setSuccess(success ? 1 : 0);
            entry.setFailReason(failReason);
            entry.setCreatedAt(LocalDateTime.ofInstant(clock.instant(), ZoneOffset.UTC));
            repository.save(entry);
        } catch (Exception e) {
            log.warn("Failed to persist login log (non-fatal)", e);
        }
    }

    /**
     * 每日清理超过保留期的日志（仅在非 test Profile 启用调度）。
     */
    @Scheduled(cron = "0 0 3 * * ?")
    @Transactional
    public void cleanupExpired() {
        LocalDateTime cutoff = LocalDateTime.ofInstant(clock.instant(), ZoneOffset.UTC)
                .minusDays(appProperties.getLoginLogRetentionDays());
        int deleted = repository.deleteOlderThan(cutoff);
        if (deleted > 0) {
            log.info("Cleaned up {} expired login_log rows.", deleted);
        }
    }

    private String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }
}
