package com.example.clubactivitysignup.api;

import com.example.clubactivitysignup.dto.auth.LoginRequest;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * P5 后端契约测试：管理端 CRUD / 状态流转、学校审批、四类角色越权与参数校验。
 * <p>真实 Spring 上下文 + 真实 MySQL，事务回滚；不污染演示数据。</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class P5ApiContractTest {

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
                .andExpect(jsonPath("$.code").value(0))
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data").path("token").asText();
    }

    private Map<String, Object> activityFields(String title, LocalDateTime start, LocalDateTime end) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("title", title);
        body.put("category", "LECTURE");
        body.put("organizer", "P5 测试社团");
        body.put("location", "测试楼 301");
        body.put("startTime", start.toString());
        body.put("endTime", end.toString());
        body.put("capacity", 30);
        body.put("description", "P5 接口契约测试");
        return body;
    }

    private String validActivityJson(String title) throws Exception {
        LocalDateTime start = LocalDateTime.now().plusDays(5).withNano(0);
        return objectMapper.writeValueAsString(activityFields(title, start, start.plusHours(2)));
    }

    private long createDraft(String adminToken, String title) throws Exception {
        String response = mockMvc.perform(post("/api/admin/activities")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validActivityJson(title)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.approvalStatus").value("DRAFT"))
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data").path("id").asLong();
    }

    private void submit(String adminToken, long id) throws Exception {
        mockMvc.perform(post("/api/admin/activities/" + id + "/submit")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.approvalStatus").value("PENDING"));
    }

    @Test
    void adminSubmitSchoolApproveAdminPublishThenPublicCanSee() throws Exception {
        String admin = login("admin");
        String school = login("school");

        long id = createDraft(admin, "P5 全流程测试活动");
        submit(admin, id);

        mockMvc.perform(get("/api/approvals/pending")
                        .header("Authorization", "Bearer " + school))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data").isArray());

        mockMvc.perform(post("/api/approvals/" + id + "/approve")
                        .header("Authorization", "Bearer " + school)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"remark\":\"同意举办\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.approvalStatus").value("APPROVED"));

        mockMvc.perform(post("/api/admin/activities/" + id + "/publish")
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.approvalStatus").value("PUBLISHED"));

        mockMvc.perform(get("/api/activities/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.title").value("P5 全流程测试活动"));
    }

    @Test
    void studentAccessAdminApiReturns403Code1003() throws Exception {
        String student = login("zhangsan");
        mockMvc.perform(get("/api/admin/activities")
                        .header("Authorization", "Bearer " + student))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(1003));
    }

    @Test
    void anonymousAccessAdminApiReturns401AndCode1002() throws Exception {
        mockMvc.perform(get("/api/admin/activities"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(1002));
    }

    @Test
    void studentAccessApprovalApiReturns403Code1003() throws Exception {
        String student = login("zhangsan");
        mockMvc.perform(get("/api/approvals/pending")
                        .header("Authorization", "Bearer " + student))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(1003));
    }

    @Test
    void rejectWithoutRemarkReturns400() throws Exception {
        String admin = login("admin");
        String school = login("school");
        long id = createDraft(admin, "P5 驳回测试活动");
        submit(admin, id);

        mockMvc.perform(post("/api/approvals/" + id + "/reject")
                        .header("Authorization", "Bearer " + school)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void endTimeBeforeStartTimeReturns400() throws Exception {
        String admin = login("admin");
        LocalDateTime start = LocalDateTime.now().plusDays(5).withNano(0);
        String badBody = objectMapper.writeValueAsString(
                activityFields("P5 时间校验测试活动", start, start.minusHours(2)));

        mockMvc.perform(post("/api/admin/activities")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void malformedJsonReturns400InsteadOf500() throws Exception {
        String admin = login("admin");
        mockMvc.perform(post("/api/admin/activities")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{title:bad}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void adminListReturnsPagedAllStatusActivities() throws Exception {
        String admin = login("admin");
        createDraft(admin, "P5 列表测试活动");

        mockMvc.perform(get("/api/admin/activities")
                        .param("page", "0")
                        .param("size", "50")
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.content").isArray())
                .andExpect(jsonPath("$.data.totalElements").isNumber());
    }

    @Test
    void schoolProcessedListReturnsArray() throws Exception {
        String school = login("school");
        mockMvc.perform(get("/api/approvals/processed")
                        .header("Authorization", "Bearer " + school))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data").isArray());
    }

    /**
     * 回归：同一浏览器会话内切换角色时，Bearer token 必须覆盖旧身份，且会话不残留 SecurityContext。
     * 修复前：admin 请求后的 session 里存了 admin 认证，学校 token 请求会被跳过 → 403/1003。
     */
    @Test
    void bearerTokenOverridesPreviousSessionIdentity() throws Exception {
        MockHttpSession session = new MockHttpSession();

        String admin = login("admin");
        mockMvc.perform(get("/api/admin/activities").session(session)
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        String school = login("school");
        mockMvc.perform(get("/api/approvals/pending").session(session)
                        .header("Authorization", "Bearer " + school))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        mockMvc.perform(get("/api/approvals/pending").session(session))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(1002));

        assertThat(session.getAttribute("SPRING_SECURITY_CONTEXT")).isNull();
    }
}
