package com.example.clubactivitysignup.api;

import com.example.clubactivitysignup.dto.auth.LoginRequest;
import com.example.clubactivitysignup.service.LoginAttemptService;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 登录失败锁定：连续 5 次失败后锁定，锁定期内即使密码正确也拒绝。
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class LoginLockTest {

    private static final String USERNAME = "zhangsan";
    private static final String PASSWORD = "Test@1234";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private LoginAttemptService loginAttemptService;

    @BeforeEach
    @AfterEach
    void resetAttempts() {
        loginAttemptService.clearFailures(USERNAME);
    }

    private ResultActions login(String password) throws Exception {
        String body = objectMapper.writeValueAsString(new LoginRequest(USERNAME, password));
        return mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    @Test
    void locksAccountAfterFiveConsecutiveFailures() throws Exception {
        for (int i = 0; i < LoginAttemptService.MAX_FAILURES; i++) {
            login("wrong-password").andExpect(status().isUnauthorized());
        }
        // 第 6 次即使密码正确，也应被锁定拒绝
        login(PASSWORD)
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value(429));
    }

    @Test
    void clearingFailuresAllowsLoginAgain() throws Exception {
        for (int i = 0; i < LoginAttemptService.MAX_FAILURES; i++) {
            login("wrong-password").andExpect(status().isUnauthorized());
        }
        loginAttemptService.clearFailures(USERNAME);
        login(PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.token").isNotEmpty());
    }
}
