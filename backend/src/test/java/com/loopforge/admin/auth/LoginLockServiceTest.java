package com.loopforge.admin.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.loopforge.admin.auth.service.LoginLockService;
import com.loopforge.admin.config.AuthProperties;
import com.loopforge.admin.config.MutableClock;

class LoginLockServiceTest {

    private LoginLockRepository repository;
    private final Map<String, LoginLock> store = new HashMap<>();
    private MutableClock clock;
    private LoginLockService service;

    @BeforeEach
    void setUp() {
        repository = mock(LoginLockRepository.class);
        when(repository.findForUpdate(anyString()))
                .thenAnswer(inv -> Optional.ofNullable(store.get(inv.getArgument(0))));
        when(repository.findById(anyString()))
                .thenAnswer(inv -> Optional.ofNullable(store.get(inv.getArgument(0))));
        when(repository.save(any(LoginLock.class))).thenAnswer(inv -> {
            LoginLock l = inv.getArgument(0);
            store.put(l.getUsername(), l);
            return l;
        });
        doAnswer(inv -> {
            store.remove(inv.getArgument(0));
            return null;
        }).when(repository).deleteById(anyString());

        AuthProperties props = new AuthProperties();
        props.setMaxFailures(5);
        props.setLockMinutes(15);

        clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        service = new LoginLockService(repository, props, clock);
    }

    @Test
    void locksOnFifthFailure() {
        for (int i = 0; i < 4; i++) {
            assertThat(service.recordFailure("admin")).isEmpty();
        }
        Optional<Long> fifth = service.recordFailure("admin");
        assertThat(fifth).isPresent();
        assertThat(fifth.get()).isEqualTo(15 * 60);
    }

    @Test
    void checkLockedReturnsRemainingSeconds() {
        for (int i = 0; i < 5; i++) {
            service.recordFailure("admin");
        }
        assertThat(service.checkLocked("admin")).contains(15 * 60L);

        clock.advance(Duration.ofMinutes(10));
        assertThat(service.checkLocked("admin")).contains(5 * 60L);
    }

    @Test
    void lockExpiresAfterWindow() {
        for (int i = 0; i < 5; i++) {
            service.recordFailure("admin");
        }
        clock.advance(Duration.ofMinutes(15).plusSeconds(1));
        assertThat(service.checkLocked("admin")).isEmpty();
    }

    @Test
    void windowResetsAfter15Minutes() {
        for (int i = 0; i < 4; i++) {
            service.recordFailure("admin");
        }
        clock.advance(Duration.ofMinutes(15).plusSeconds(1));
        // 新窗口内第一次失败，计数重置为 1，不触发锁定
        assertThat(service.recordFailure("admin")).isEmpty();
        assertThat(store.get("admin").getFailCount()).isEqualTo(1);
    }

    @Test
    void clearRemovesLock() {
        for (int i = 0; i < 5; i++) {
            service.recordFailure("admin");
        }
        assertThat(service.checkLocked("admin")).isPresent();
        service.clear("admin");
        assertThat(service.checkLocked("admin")).isEmpty();
        assertThat(store).doesNotContainKey("admin");
    }

    @Test
    void lockedAccountDoesNotCountMoreFailures() {
        for (int i = 0; i < 5; i++) {
            service.recordFailure("admin");
        }
        // 锁定期内再次记录失败不应继续计数（防御性分支）
        assertThat(service.recordFailure("admin")).isEmpty();
        assertThat(store.get("admin").getFailCount()).isEqualTo(5);
    }
}
