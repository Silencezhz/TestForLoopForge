package com.loopforge.admin.auth.service;

import java.time.Clock;
import java.util.Optional;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.loopforge.admin.auth.dto.LoginRequest;
import com.loopforge.admin.auth.dto.LoginResponse;
import com.loopforge.admin.auth.dto.UserInfo;
import com.loopforge.admin.auth.security.JwtService;
import com.loopforge.admin.common.InvalidCredentialsException;
import com.loopforge.admin.common.TooManyAttemptsException;
import com.loopforge.admin.user.SysUser;
import com.loopforge.admin.user.UserService;

/**
 * 登录编排：锁检查 → 哑哈希统一耗时 → 成败分支 → 清锁/计次 → 日志 → 签发。
 */
@Service
public class AuthService {

    /**
     * 账号不存在时仍执行一次等成本 BCrypt，对齐响应时间，降低时间侧信道枚举。
     * 常量哈希为 cost=10 的合法 BCrypt（对应任意口令，仅用于耗时对齐）。
     */
    private static final String DUMMY_BCRYPT_HASH =
            "$2b$10$gcdB2jUIQznzCp1.LwntUOws7//TXHMksmM2BsrkUZvhmAAIPgSjq";

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    private final LoginLockService lockService;
    private final LoginLogService logService;
    private final JwtService jwtService;
    private final Clock clock;

    public AuthService(UserService userService,
                       PasswordEncoder passwordEncoder,
                       LoginLockService lockService,
                       LoginLogService logService,
                       JwtService jwtService,
                       Clock clock) {
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
        this.lockService = lockService;
        this.logService = logService;
        this.jwtService = jwtService;
        this.clock = clock;
    }

    public LoginResponse login(LoginRequest request, String ip, String userAgent) {
        String normalized = request.username().trim().toLowerCase();

        Optional<Long> locked = lockService.checkLocked(normalized);
        if (locked.isPresent()) {
            logService.record(normalized, ip, userAgent, false, "LOCKED_OUT");
            throw new TooManyAttemptsException(locked.get());
        }

        Optional<SysUser> userOpt = userService.findByUsername(normalized);
        String candidateHash = userOpt.map(SysUser::getPasswordHash).orElse(DUMMY_BCRYPT_HASH);
        // 恒执行一次 BCrypt（含账号不存在/禁用），对齐耗时
        boolean matches = passwordEncoder.matches(request.password(), candidateHash);

        if (userOpt.isEmpty()) {
            handleFailure(normalized, ip, userAgent, "ACCOUNT_NOT_FOUND");
            throw new InvalidCredentialsException();
        }

        SysUser user = userOpt.get();
        if (user.getStatus() == null || user.getStatus() != 1) {
            handleFailure(normalized, ip, userAgent, "ACCOUNT_DISABLED");
            throw new InvalidCredentialsException();
        }

        if (!matches) {
            handleFailure(normalized, ip, userAgent, "BAD_CREDENTIALS");
            throw new InvalidCredentialsException();
        }

        lockService.clear(normalized);
        logService.record(normalized, ip, userAgent, true, null);

        String token = jwtService.issue(user.getId(), user.getRoles());
        return new LoginResponse(token, jwtService.getTtlSeconds(), UserInfo.from(user));
    }

    private void handleFailure(String username, String ip, String userAgent, String failReason) {
        Optional<Long> justLocked = lockService.recordFailure(username);
        logService.record(username, ip, userAgent, false, failReason);
        if (justLocked.isPresent()) {
            throw new TooManyAttemptsException(justLocked.get());
        }
    }
}
