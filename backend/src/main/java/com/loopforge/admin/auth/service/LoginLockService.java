package com.loopforge.admin.auth.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.loopforge.admin.auth.LoginLock;
import com.loopforge.admin.auth.LoginLockRepository;
import com.loopforge.admin.config.AuthProperties;

/**
 * 失败锁定：按规范化用户名计数，15 分钟窗口内达到阈值后锁定 15 分钟。
 * 时间统一取自注入的 {@link Clock}；并发更新用行锁（{@code SELECT ... FOR UPDATE}）。
 */
@Service
public class LoginLockService {

    private final LoginLockRepository repository;
    private final AuthProperties properties;
    private final Clock clock;

    public LoginLockService(LoginLockRepository repository, AuthProperties properties, Clock clock) {
        this.repository = repository;
        this.properties = properties;
        this.clock = clock;
    }

    /**
     * 若处于锁定期，返回剩余秒数；否则返回 empty。
     */
    public Optional<Long> checkLocked(String username) {
        LocalDateTime now = now();
        return repository.findById(username)
                .filter(l -> l.getLockedUntil() != null && l.getLockedUntil().isAfter(now))
                .map(l -> {
                    long remaining = java.time.Duration.between(now, l.getLockedUntil()).getSeconds();
                    return Math.max(1, remaining);
                });
    }

    /**
     * 记录一次失败；若本次失败恰好触发锁定，返回锁定时长（秒）。
     */
    @Transactional
    public Optional<Long> recordFailure(String username) {
        LocalDateTime now = now();
        LoginLock lock = repository.findForUpdate(username).orElse(null);

        if (lock == null) {
            lock = new LoginLock(username, 1, now, null, now);
        } else if (lock.getLockedUntil() != null && lock.getLockedUntil().isAfter(now)) {
            // 锁定期不计数（防御性；正常流程在 checkLocked 已短路）
            lock.setUpdatedAt(now);
            repository.save(lock);
            return Optional.empty();
        } else if (now.isAfter(lock.getWindowStart().plusMinutes(properties.getLockMinutes()))) {
            // 统计窗口已过，重置
            lock.setFailCount(1);
            lock.setWindowStart(now);
            lock.setLockedUntil(null);
        } else {
            lock.setFailCount(lock.getFailCount() + 1);
        }

        if (lock.getFailCount() >= properties.getMaxFailures()) {
            lock.setLockedUntil(now.plusMinutes(properties.getLockMinutes()));
        }
        lock.setUpdatedAt(now);
        repository.save(lock);

        if (lock.getLockedUntil() != null) {
            long remaining = Math.max(1,
                    java.time.Duration.between(now, lock.getLockedUntil()).getSeconds());
            return Optional.of(remaining);
        }
        return Optional.empty();
    }

    /**
     * 登录成功清零锁定状态。
     */
    @Transactional
    public void clear(String username) {
        repository.deleteById(username);
    }

    private LocalDateTime now() {
        return LocalDateTime.ofInstant(clock.instant(), ZoneOffset.UTC);
    }
}
