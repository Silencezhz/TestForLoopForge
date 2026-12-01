package com.loopforge.admin.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.loopforge.admin.config.MutableClock;
import com.loopforge.admin.config.TestClockConfig;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestClockConfig.class)
class LockExpiryIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MutableClock clock;

    @Autowired
    private LoginLockRepository lockRepository;

    @Autowired
    private TokenBlacklistRepository blacklistRepository;

    @BeforeEach
    void cleanUp() {
        lockRepository.deleteAll();
        blacklistRepository.deleteAll();
    }

    private MvcResult login(String username, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\",\"rememberMe\":false}"))
                .andReturn();
    }

    @Test
    void lockExpiresAfter15Minutes() throws Exception {
        for (int i = 0; i < 5; i++) {
            assertThat(login("admin", "wrong").getResponse().getStatus()).isEqualTo(i < 4 ? 401 : 429);
        }

        // 锁定期内正确密码仍被拒绝
        assertThat(login("admin", "Admin@123456").getResponse().getStatus()).isEqualTo(429);

        // 推进 15 分钟后解锁，正确密码可登录
        clock.advance(Duration.ofMinutes(15).plusSeconds(1));
        assertThat(login("admin", "Admin@123456").getResponse().getStatus()).isEqualTo(200);
    }
}
