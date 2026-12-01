package com.loopforge.admin.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.loopforge.admin.auth.security.JwtService;
import com.loopforge.admin.config.AuthProperties;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;

class JwtServiceTest {

    private static final String SECRET = "0123456789abcdef0123456789abcdef0123456789abcdef";

    private AuthProperties props() {
        AuthProperties p = new AuthProperties();
        p.setJwtSecret(SECRET);
        p.setJwtTtlSeconds(7200);
        p.setBcryptCost(10);
        return p;
    }

    @Test
    void issueAndParseRoundTrip() {
        JwtService jwt = new JwtService(props(), Clock.systemUTC());

        String token = jwt.issue(42L, List.of("ADMIN", "USER"));
        Claims claims = jwt.parse(token);

        assertThat(claims.getSubject()).isEqualTo("42");
        assertThat(claims.getId()).isNotBlank();
        assertThat(claims.getExpiration())
                .isAfter(Date.from(Instant.now()))
                .isBefore(Date.from(Instant.now().plusSeconds(7300)));
    }

    @Test
    void rejectsMalformedToken() {
        JwtService jwt = new JwtService(props(), Clock.systemUTC());
        assertThatThrownBy(() -> jwt.parse("not-a-valid-token"))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void rejectsTokenSignedWithDifferentKey() {
        AuthProperties other = props();
        other.setJwtSecret("fedcba9876543210fedcba9876543210fedcba9876543210");

        JwtService issuer = new JwtService(props(), Clock.systemUTC());
        JwtService verifier = new JwtService(other, Clock.systemUTC());

        String token = issuer.issue(1L, List.of("ADMIN"));
        assertThatThrownBy(() -> verifier.parse(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void rejectsExpiredToken() {
        Clock fixed = Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneId.of("UTC"));
        JwtService issuer = new JwtService(props(), fixed);
        String token = issuer.issue(1L, List.of("ADMIN"));

        Clock later = Clock.fixed(Instant.parse("2026-01-01T03:00:00Z"), ZoneId.of("UTC"));
        JwtService verifier = new JwtService(props(), later);

        assertThatThrownBy(() -> verifier.parse(token)).isInstanceOf(JwtException.class);
    }
}
