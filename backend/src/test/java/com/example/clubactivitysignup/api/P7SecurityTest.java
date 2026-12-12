package com.example.clubactivitysignup.api;

import com.example.clubactivitysignup.dto.auth.LoginRequest;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * P7 安全加固契约测试：安全响应头、请求体上限、REST 出参不含密码。
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class P7SecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String login(String username) throws Exception {
        String body = objectMapper.writeValueAsString(new LoginRequest(username, "Test@1234"));
        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data").path("token").asText();
    }

    @Test
    void securityHeadersArePresent() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("X-XSS-Protection", "1; mode=block"))
                .andExpect(header().string("Content-Security-Policy",
                        org.hamcrest.Matchers.containsString("default-src 'self'")));
    }

    @Test
    void oversizedJsonBodyReturns413() throws Exception {
        String admin = login("admin");
        String bigBody = "{\"title\":\"" + "x".repeat(200 * 1024) + "\"}";

        mockMvc.perform(post("/api/admin/activities")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bigBody))
                .andExpect(status().is(413))
                .andExpect(jsonPath("$.code").value(413));
    }

    @Test
    void restResponsesNeverExposePassword() throws Exception {
        String admin = login("admin");
        String student = login("zhangsan");

        String[] bodies = {
                mockMvc.perform(get("/api/activities")).andReturn().getResponse().getContentAsString(),
                mockMvc.perform(get("/api/activities/1")).andReturn().getResponse().getContentAsString(),
                mockMvc.perform(get("/api/admin/activities").header("Authorization", "Bearer " + admin))
                        .andReturn().getResponse().getContentAsString(),
                mockMvc.perform(get("/api/stats/overview").header("Authorization", "Bearer " + admin))
                        .andReturn().getResponse().getContentAsString(),
                mockMvc.perform(get("/api/registrations/mine").header("Authorization", "Bearer " + student))
                        .andReturn().getResponse().getContentAsString()
        };

        for (String body : bodies) {
            assertThat(body.toLowerCase()).doesNotContain("password");
            assertThat(body.toLowerCase()).doesNotContain("$2a$");
        }
    }
}
