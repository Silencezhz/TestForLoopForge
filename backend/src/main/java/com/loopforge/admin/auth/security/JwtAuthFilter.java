package com.loopforge.admin.auth.security;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.loopforge.admin.auth.service.TokenBlacklistService;
import com.loopforge.admin.user.SysUser;
import com.loopforge.admin.user.UserService;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 认证过滤器：提取 Bearer → 验签 → 查黑名单 → 加载用户 → 建立 SecurityContext。
 * 白名单（登录接口）与静态资源放行；令牌缺失时交由授权规则决定。
 */
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    public static final String ATTR_JTI = "auth.jti";
    public static final String ATTR_USER_ID = "auth.userId";
    public static final String ATTR_EXPIRES_AT = "auth.expiresAt";

    private static final String LOGIN_PATH = "/api/auth/login";

    private final JwtService jwtService;
    private final TokenBlacklistService blacklistService;
    private final UserService userService;
    private final AuthEntryPoint entryPoint;

    public JwtAuthFilter(JwtService jwtService,
                         TokenBlacklistService blacklistService,
                         UserService userService,
                         AuthEntryPoint entryPoint) {
        this.jwtService = jwtService;
        this.blacklistService = blacklistService;
        this.userService = userService;
        this.entryPoint = entryPoint;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = request.getRequestURI();
        if (!path.startsWith("/api/") || LOGIN_PATH.equals(path)) {
            chain.doFilter(request, response);
            return;
        }

        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith("Bearer ")) {
            chain.doFilter(request, response);
            return;
        }

        String token = header.substring(7).trim();
        try {
            Claims claims = jwtService.parse(token);
            String jti = claims.getId();
            if (jti == null || blacklistService.isRevoked(jti)) {
                entryPoint.commence(request, response,
                        new InsufficientAuthenticationException("Token revoked or missing jti"));
                return;
            }

            Long userId;
            try {
                userId = Long.valueOf(claims.getSubject());
            } catch (NumberFormatException ex) {
                entryPoint.commence(request, response,
                        new InsufficientAuthenticationException("Invalid subject"));
                return;
            }

            Optional<SysUser> userOpt = userService.findActiveById(userId);
            if (userOpt.isEmpty()) {
                entryPoint.commence(request, response,
                        new InsufficientAuthenticationException("User not found or disabled"));
                return;
            }

            SysUser user = userOpt.get();
            AuthUser principal = new AuthUser(
                    user.getId(), user.getUsername(), user.getDisplayName(), user.getRoles());
            List<SimpleGrantedAuthority> authorities = principal.roles().stream()
                    .map(r -> new SimpleGrantedAuthority("ROLE_" + r))
                    .toList();
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(principal, null, authorities);
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);

            Instant expiresAt = claims.getExpiration() != null
                    ? claims.getExpiration().toInstant() : Instant.now();
            request.setAttribute(ATTR_JTI, jti);
            request.setAttribute(ATTR_USER_ID, user.getId());
            request.setAttribute(ATTR_EXPIRES_AT, expiresAt);

            chain.doFilter(request, response);
        } catch (JwtException | IllegalArgumentException ex) {
            entryPoint.commence(request, response,
                    new InsufficientAuthenticationException("Invalid token", ex));
        }
    }
}
