package com.loopforge.admin.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthLoginIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private LoginLockRepository lockRepository;

    @Autowired
    private TokenBlacklistRepository blacklistRepository;

    @Autowired
    private LoginLogRepository logRepository;

    @BeforeEach
    void cleanUp() {
        lockRepository.deleteAll();
        blacklistRepository.deleteAll();
        logRepository.deleteAll();
    }

    private MvcResult login(String username, String password) throws Exception {
        String body = "{\"username\":\"" + username + "\",\"password\":\"" + password + "\",\"rememberMe\":false}";
        return mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andReturn();
    }

    @Test
    void loginSuccess() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"Admin@123456\",\"rememberMe\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.expiresIn").value(7200))
                .andExpect(jsonPath("$.user.id").isNumber())
                .andExpect(jsonPath("$.user.username").value("admin"))
                .andExpect(jsonPath("$.user.roles[0]").value("ADMIN"));
    }

    @Test
    void wrongPasswordAndUnknownUserSameResponse() throws Exception {
        MvcResult wrong = login("admin", "wrong-password");
        MvcResult unknown = login("ghost", "whatever");

        assertThat(wrong.getResponse().getStatus()).isEqualTo(401);
        assertThat(unknown.getResponse().getStatus()).isEqualTo(401);
        assertThat(wrong.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .isEqualTo(unknown.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .contains("AUTH_INVALID_CREDENTIALS")
                .contains("账号或密码错误");
    }

    @Test
    void blankCredentials400() throws Exception {
        assertThat(login("", "pwd").getResponse().getStatus()).isEqualTo(400);
        assertThat(login("admin", "").getResponse().getStatus()).isEqualTo(400);
        assertThat(login("", "").getResponse().getStatus()).isEqualTo(400);

        String body = login("  ", "pwd").getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(body).contains("AUTH_BAD_REQUEST");
    }

    @Test
    void fiveFailuresLock429() throws Exception {
        for (int i = 0; i < 4; i++) {
            assertThat(login("admin", "wrong").getResponse().getStatus()).isEqualTo(401);
        }
        MvcResult fifth = login("admin", "wrong");
        assertThat(fifth.getResponse().getStatus()).isEqualTo(429);
        assertThat(fifth.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .contains("AUTH_TOO_MANY_ATTEMPTS");
        assertThat(fifth.getResponse().getHeader("Retry-After")).isNotBlank();

        // 锁定期内正确密码也 429
        assertThat(login("admin", "Admin@123456").getResponse().getStatus()).isEqualTo(429);
    }

    @Autowired
    private com.loopforge.admin.user.SysUserRepository sysUserRepository;

    @Test
    void passwordStoredAsBcryptHash() {
        com.loopforge.admin.user.SysUser admin = sysUserRepository.findByUsername("admin").orElseThrow();
        assertThat(admin.getPasswordHash())
                .startsWith("$2")
                .hasSize(60)
                .isNotEqualTo("Admin@123456");
    }
}
