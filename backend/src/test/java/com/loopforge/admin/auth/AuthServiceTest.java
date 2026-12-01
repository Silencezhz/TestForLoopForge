package com.loopforge.admin.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.loopforge.admin.auth.dto.LoginRequest;
import com.loopforge.admin.auth.dto.LoginResponse;
import com.loopforge.admin.auth.security.JwtService;
import com.loopforge.admin.auth.service.AuthService;
import com.loopforge.admin.auth.service.LoginLockService;
import com.loopforge.admin.auth.service.LoginLogService;
import com.loopforge.admin.common.InvalidCredentialsException;
import com.loopforge.admin.common.TooManyAttemptsException;
import com.loopforge.admin.user.SysUser;
import com.loopforge.admin.user.UserService;

class AuthServiceTest {

    private UserService userService;
    private PasswordEncoder passwordEncoder;
    private LoginLockService lockService;
    private LoginLogService logService;
    private JwtService jwtService;
    private AuthService service;

    @BeforeEach
    void setUp() {
        userService = mock(UserService.class);
        passwordEncoder = mock(PasswordEncoder.class);
        lockService = mock(LoginLockService.class);
        logService = mock(LoginLogService.class);
        jwtService = mock(JwtService.class);
        service = new AuthService(userService, passwordEncoder, lockService, logService, jwtService, Clock.systemUTC());
    }

    private SysUser activeUser() {
        SysUser u = new SysUser();
        u.setId(1L);
        u.setUsername("admin");
        u.setPasswordHash("$2a$10$hash");
        u.setDisplayName("管理员");
        u.setStatus(1);
        u.setRoles(List.of("ADMIN"));
        return u;
    }

    private LoginRequest request(String user, String pass) {
        return new LoginRequest(user, pass, false);
    }

    @Test
    void loginSuccessIssuesTokenAndClearsLock() {
        SysUser user = activeUser();
        when(userService.findByUsername("admin")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("secret", user.getPasswordHash())).thenReturn(true);
        when(jwtService.issue(anyLong(), any())).thenReturn("jwt-token");
        when(jwtService.getTtlSeconds()).thenReturn(7200L);

        LoginResponse resp = service.login(request(" Admin ", "secret"), "127.0.0.1", "UA");

        assertThat(resp.token()).isEqualTo("jwt-token");
        assertThat(resp.expiresIn()).isEqualTo(7200L);
        assertThat(resp.user().username()).isEqualTo("admin");
        verify(lockService).clear("admin");
        verify(logService).record("admin", "127.0.0.1", "UA", true, null);
    }

    @Test
    void unknownUserRunsDummyHashAndThrowsInvalidCredentials() {
        when(userService.findByUsername("ghost")).thenReturn(Optional.empty());
        when(passwordEncoder.matches(anyString(), anyString())).thenReturn(false);

        assertThatThrownBy(() -> service.login(request("ghost", "x"), "ip", "ua"))
                .isInstanceOf(InvalidCredentialsException.class);

        verify(passwordEncoder).matches(eq("x"), anyString()); // 哑哈希仍执行
        verify(lockService).recordFailure("ghost");
        verify(logService).record("ghost", "ip", "ua", false, "ACCOUNT_NOT_FOUND");
    }

    @Test
    void wrongPasswordThrowsInvalidCredentials() {
        SysUser user = activeUser();
        when(userService.findByUsername("admin")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", user.getPasswordHash())).thenReturn(false);

        assertThatThrownBy(() -> service.login(request("admin", "wrong"), "ip", "ua"))
                .isInstanceOf(InvalidCredentialsException.class);
        verify(logService).record("admin", "ip", "ua", false, "BAD_CREDENTIALS");
    }

    @Test
    void disabledAccountThrowsInvalidCredentials() {
        SysUser user = activeUser();
        user.setStatus(0);
        when(userService.findByUsername("admin")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(anyString(), anyString())).thenReturn(true);

        assertThatThrownBy(() -> service.login(request("admin", "secret"), "ip", "ua"))
                .isInstanceOf(InvalidCredentialsException.class);
        verify(logService).record("admin", "ip", "ua", false, "ACCOUNT_DISABLED");
        verify(lockService, never()).clear(anyString());
    }

    @Test
    void lockedAccountThrowsTooManyAttempts() {
        when(lockService.checkLocked("admin")).thenReturn(Optional.of(120L));

        assertThatThrownBy(() -> service.login(request("admin", "secret"), "ip", "ua"))
                .isInstanceOf(TooManyAttemptsException.class);
        verify(logService).record("admin", "ip", "ua", false, "LOCKED_OUT");
        verify(userService, never()).findByUsername(anyString());
    }

    @Test
    void fifthFailureThrowsTooManyAttempts() {
        SysUser user = activeUser();
        when(userService.findByUsername("admin")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", user.getPasswordHash())).thenReturn(false);
        when(lockService.recordFailure("admin")).thenReturn(Optional.of(900L));

        assertThatThrownBy(() -> service.login(request("admin", "wrong"), "ip", "ua"))
                .isInstanceOf(TooManyAttemptsException.class);
    }
}
