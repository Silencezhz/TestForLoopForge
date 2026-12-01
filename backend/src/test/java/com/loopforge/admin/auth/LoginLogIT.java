package com.loopforge.admin.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LoginLogIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private LoginLogRepository logRepository;

    @Autowired
    private LoginLockRepository lockRepository;

    @BeforeEach
    void cleanUp() {
        logRepository.deleteAll();
        lockRepository.deleteAll();
    }

    private void login(String username, String password) throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("User-Agent", "integration-test-agent")
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\",\"rememberMe\":false}"))
                .andReturn();
    }

    @Test
    void recordsSuccessAndFailure() throws Exception {
        login("admin", "Admin@123456");
        login("admin", "wrong");

        List<LoginLog> logs = logRepository.findAll();
        assertThat(logs).hasSize(2);
        assertThat(logs).anyMatch(l -> l.getUsername().equals("admin")
                && l.getSuccess() == 1
                && l.getFailReason() == null);
        assertThat(logs).anyMatch(l -> l.getUsername().equals("admin")
                && l.getSuccess() == 0
                && "BAD_CREDENTIALS".equals(l.getFailReason()));
        assertThat(logs).allMatch(l -> "127.0.0.1".equals(l.getIp())
                && l.getCreatedAt() != null
                && "integration-test-agent".equals(l.getUserAgent()));
    }
}
