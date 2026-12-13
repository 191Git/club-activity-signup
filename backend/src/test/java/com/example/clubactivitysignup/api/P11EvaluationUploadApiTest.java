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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * P11 契约测试：活动评价（阶段 3）与安全上传（阶段 4）。
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class P11EvaluationUploadApiTest {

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

    private static String evalBody(int rating, String content) {
        return "{\"rating\":" + rating + ",\"content\":\"" + content + "\",\"isAnonymous\":false}";
    }

    @Test
    void anonymousCanListEvaluationsWithoutSensitiveFields() throws Exception {
        String body = mockMvc.perform(get("/api/activities/1/evaluations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.content").isArray())
                .andReturn().getResponse().getContentAsString();

        assertThat(body.toLowerCase()).doesNotContain("userid");
        assertThat(body.toLowerCase()).doesNotContain("username");
        assertThat(body.toLowerCase()).doesNotContain("realname");
        assertThat(body.toLowerCase()).doesNotContain("phone");
        assertThat(body.toLowerCase()).doesNotContain("studentid");
    }

    @Test
    void anonymousCannotPostEvaluation() throws Exception {
        mockMvc.perform(post("/api/activities/1/evaluations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(evalBody(5, "匿名想评价")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(1002));
    }

    @Test
    void studentCanPostEvaluation() throws Exception {
        String token = login("zhangsan");
        String body = mockMvc.perform(post("/api/activities/1/evaluations")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(evalBody(5, "P11 测试评价：活动组织得很好")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.rating").value(5))
                .andReturn().getResponse().getContentAsString();

        assertThat(body.toLowerCase()).doesNotContain("userid");
        assertThat(body.toLowerCase()).doesNotContain("realname");
        assertThat(body.toLowerCase()).doesNotContain("phone");
    }

    @Test
    void duplicateEvaluationIsRejected() throws Exception {
        String token = login("zhangsan");
        mockMvc.perform(post("/api/activities/1/evaluations")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(evalBody(4, "P11 第一次评价")))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/activities/1/evaluations")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(evalBody(3, "P11 第二次评价")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void bannedWordEvaluationIsRejected() throws Exception {
        String token = login("zhangsan");
        mockMvc.perform(post("/api/activities/1/evaluations")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(evalBody(1, "你这个傻逼")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void evaluationListHasPageStructure() throws Exception {
        mockMvc.perform(get("/api/activities/1/evaluations?page=0&size=5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.number").value(0))
                .andExpect(jsonPath("$.data.size").value(5))
                .andExpect(jsonPath("$.data.content").isArray())
                .andExpect(jsonPath("$.data.totalElements").isNumber());
    }
}
