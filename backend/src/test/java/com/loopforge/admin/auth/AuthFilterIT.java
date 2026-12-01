package com.loopforge.admin.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.loopforge.admin.auth.security.JwtService;
import com.loopforge.admin.config.AuthProperties;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthFilterIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuthProperties authProperties;

    @Test
    void missingToken401() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_UNAUTHORIZED"));
    }

    @Test
    void forgedToken401() throws Exception {
        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer eyJhbGciOiJIUzI1NiJ9.forged.signature"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_UNAUTHORIZED"));
    }

    @Test
    void expiredToken401() throws Exception {
        // 用同一密钥但固定在过去的时间签发，制造过期令牌
        JwtService pastIssuer = new JwtService(authProperties,
                Clock.fixed(Instant.now().minusSeconds(3 * 3600), ZoneId.of("UTC")));
        String expiredToken = pastIssuer.issue(1L, List.of("ADMIN"));

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_UNAUTHORIZED"));
    }

    @Test
    void loginEndpointIsWhitelisted() throws Exception {
        // 登录接口无需令牌即可到达 Controller：参数不合法返回 400 而非 401
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .post("/api/auth/login")
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"\",\"password\":\"x\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("AUTH_BAD_REQUEST"));
    }
}
