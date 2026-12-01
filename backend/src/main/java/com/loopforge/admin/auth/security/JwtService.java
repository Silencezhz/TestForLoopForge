package com.loopforge.admin.auth.security;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import javax.crypto.SecretKey;

import org.springframework.stereotype.Service;

import com.loopforge.admin.config.AuthProperties;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

/**
 * JWT 签发与解析（HS256）。密钥来自配置，长度在 {@link AuthProperties} 启动校验。
 */
@Service
public class JwtService {

    private final SecretKey key;
    private final long ttlSeconds;
    private final Clock clock;

    public JwtService(AuthProperties properties, Clock clock) {
        this.key = Keys.hmacShaKeyFor(properties.getJwtSecret().getBytes(StandardCharsets.UTF_8));
        this.ttlSeconds = properties.getJwtTtlSeconds();
        this.clock = clock;
    }

    /**
     * 签发令牌：sub=用户 id、jti=UUID、roles、iat、exp。
     */
    public String issue(long userId, List<String> roles) {
        Instant now = clock.instant();
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .id(UUID.randomUUID().toString())
                .claim("roles", roles)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(ttlSeconds)))
                .signWith(key)
                .compact();
    }

    /**
     * 解析并校验签名与过期；签名不符/过期/格式错误抛出 {@link io.jsonwebtoken.JwtException}。
     */
    public Claims parse(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }

    public long getTtlSeconds() {
        return ttlSeconds;
    }
}
