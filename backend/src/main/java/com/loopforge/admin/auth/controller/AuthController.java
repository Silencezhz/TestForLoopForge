package com.loopforge.admin.auth.controller;

import java.time.Instant;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.loopforge.admin.auth.dto.LoginRequest;
import com.loopforge.admin.auth.dto.LoginResponse;
import com.loopforge.admin.auth.dto.UserInfo;
import com.loopforge.admin.auth.security.AuthUser;
import com.loopforge.admin.auth.security.JwtAuthFilter;
import com.loopforge.admin.auth.service.AuthService;
import com.loopforge.admin.auth.service.ClientIpResolver;
import com.loopforge.admin.auth.service.TokenBlacklistService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final TokenBlacklistService tokenBlacklistService;
    private final ClientIpResolver clientIpResolver;

    public AuthController(AuthService authService,
                          TokenBlacklistService tokenBlacklistService,
                          ClientIpResolver clientIpResolver) {
        this.authService = authService;
        this.tokenBlacklistService = tokenBlacklistService;
        this.clientIpResolver = clientIpResolver;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request,
                                               HttpServletRequest http) {
        String ip = clientIpResolver.resolve(http);
        String userAgent = http.getHeader("User-Agent");
        LoginResponse response = authService.login(request, ip, userAgent);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(response);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest http) {
        String jti = (String) http.getAttribute(JwtAuthFilter.ATTR_JTI);
        Long userId = (Long) http.getAttribute(JwtAuthFilter.ATTR_USER_ID);
        Instant expiresAt = (Instant) http.getAttribute(JwtAuthFilter.ATTR_EXPIRES_AT);
        tokenBlacklistService.revoke(jti, userId, expiresAt == null ? Instant.now() : expiresAt);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public UserInfo me(Authentication authentication) {
        AuthUser principal = (AuthUser) authentication.getPrincipal();
        return principal.toUserInfo();
    }
}
