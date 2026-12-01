package com.loopforge.admin.auth.service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.loopforge.admin.auth.TokenBlacklist;
import com.loopforge.admin.auth.TokenBlacklistRepository;

/**
 * 令牌黑名单（jti），实现"退出即失效"。写入幂等：唯一键冲突视为成功。
 */
@Service
public class TokenBlacklistService {

    private static final Logger log = LoggerFactory.getLogger(TokenBlacklistService.class);

    private final TokenBlacklistRepository repository;
    private final Clock clock;

    public TokenBlacklistService(TokenBlacklistRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Transactional
    public void revoke(String jti, Long userId, Instant expiresAt) {
        if (jti == null || jti.isBlank()) {
            return;
        }
        try {
            if (!repository.existsById(jti)) {
                TokenBlacklist entry = new TokenBlacklist();
                entry.setJti(jti);
                entry.setUserId(userId == null ? 0L : userId);
                entry.setExpiresAt(LocalDateTime.ofInstant(expiresAt, ZoneOffset.UTC));
                entry.setRevokedAt(LocalDateTime.ofInstant(clock.instant(), ZoneOffset.UTC));
                repository.save(entry);
            }
        } catch (DataIntegrityViolationException e) {
            // 幂等：并发/重复注销时唯一键冲突视为成功
            log.debug("Token already revoked (idempotent): jti={}", jti);
        }
    }

    @Transactional(readOnly = true)
    public boolean isRevoked(String jti) {
        return jti != null && repository.existsById(jti);
    }

    @Scheduled(cron = "0 10 3 * * ?")
    @Transactional
    public void cleanupExpired() {
        int deleted = repository.deleteByExpiresAtBefore(
                LocalDateTime.ofInstant(clock.instant(), ZoneOffset.UTC));
        if (deleted > 0) {
            log.info("Cleaned up {} expired blacklist entries.", deleted);
        }
    }
}
