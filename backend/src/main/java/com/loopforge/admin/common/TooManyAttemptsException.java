package com.loopforge.admin.common;

/**
 * 账号锁定，映射 429 AUTH_TOO_MANY_ATTEMPTS + Retry-After。
 */
public class TooManyAttemptsException extends AuthException {

    private final long retryAfterSeconds;

    public TooManyAttemptsException(long retryAfterSeconds) {
        super(ErrorCode.TOO_MANY_ATTEMPTS);
        this.retryAfterSeconds = retryAfterSeconds;
    }

    public long getRetryAfterSeconds() {
        return retryAfterSeconds;
    }
}
