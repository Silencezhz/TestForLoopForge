package com.loopforge.admin.config;

import java.nio.charset.StandardCharsets;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 认证配置绑定（前缀 auth）。JWT 密钥与 BCrypt cost 在启动时 fail-fast 校验。
 */
@ConfigurationProperties(prefix = "auth")
public class AuthProperties implements InitializingBean {

    private String jwtSecret = "";
    private long jwtTtlSeconds = 7200;
    private int maxFailures = 5;
    private int lockMinutes = 15;
    private int bcryptCost = 10;

    @Override
    public void afterPropertiesSet() {
        if (jwtSecret == null || jwtSecret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException(
                    "AUTH_JWT_SECRET must be configured (>= 32 bytes). Refusing to start with a missing or weak secret.");
        }
        if (bcryptCost < 10) {
            throw new IllegalStateException("AUTH_BCRYPT_COST must be >= 10.");
        }
        if (maxFailures < 1) {
            throw new IllegalStateException("AUTH_MAX_FAILURES must be >= 1.");
        }
        if (lockMinutes < 1) {
            throw new IllegalStateException("AUTH_LOCK_MINUTES must be >= 1.");
        }
    }

    public String getJwtSecret() {
        return jwtSecret;
    }

    public void setJwtSecret(String jwtSecret) {
        this.jwtSecret = jwtSecret;
    }

    public long getJwtTtlSeconds() {
        return jwtTtlSeconds;
    }

    public void setJwtTtlSeconds(long jwtTtlSeconds) {
        this.jwtTtlSeconds = jwtTtlSeconds;
    }

    public int getMaxFailures() {
        return maxFailures;
    }

    public void setMaxFailures(int maxFailures) {
        this.maxFailures = maxFailures;
    }

    public int getLockMinutes() {
        return lockMinutes;
    }

    public void setLockMinutes(int lockMinutes) {
        this.lockMinutes = lockMinutes;
    }

    public int getBcryptCost() {
        return bcryptCost;
    }

    public void setBcryptCost(int bcryptCost) {
        this.bcryptCost = bcryptCost;
    }
}
