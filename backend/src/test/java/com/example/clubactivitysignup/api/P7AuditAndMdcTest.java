package com.example.clubactivitysignup.api;

import com.example.clubactivitysignup.dto.auth.LoginRequest;
import com.example.clubactivitysignup.entity.AuditLog;
import com.example.clubactivitysignup.repository.AuditLogRepository;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * P7 第二步：requestId 响应头 + 审计日志落库验证。
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class P7AuditAndMdcTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AuditLogRepository auditLogRepository;

    private String login(String username) throws Exception {
        String body = objectMapper.writeValueAsString(new LoginRequest(username, "Test@1234"));
        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data").path("token").asText();
    }

    private long createAndSubmit(String adminToken, String title) throws Exception {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("title", title);
        payload.put("category", "LECTURE");
        payload.put("organizer", "P7 审计测试社团");
        payload.put("location", "测试楼 201");
        payload.put("startTime", LocalDateTime.now().plusDays(6).withNano(0).toString());
        payload.put("endTime", LocalDateTime.now().plusDays(6).plusHours(2).withNano(0).toString());
        payload.put("capacity", 30);
        payload.put("description", "P7 审计与 MDC 测试数据");

        String response = mockMvc.perform(post("/api/admin/activities")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(response).path("data").path("id").asLong();

        mockMvc.perform(post("/api/admin/activities/" + id + "/submit")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        return id;
    }

    @Test
    void requestIdHeaderIsPresent() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-Request-Id"))
                .andReturn();
        String requestId = result.getResponse().getHeader("X-Request-Id");
        assertThat(requestId).isNotBlank();
    }

    @Test
    void approveWritesAuditLog() throws Exception {
        String admin = login("admin");
        long activityId = createAndSubmit(admin, "P7-COV-审计-通过");

        String school = login("school");
        mockMvc.perform(post("/api/approvals/" + activityId + "/approve")
                        .header("Authorization", "Bearer " + school)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"remark\":\"P7 审计通过\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        List<AuditLog> logs = auditLogRepository
                .findByActionAndTargetIdOrderByCreatedAtDesc("APPROVE_ACTIVITY", activityId);
        assertThat(logs).isNotEmpty();
        assertThat(logs.get(0).getTargetType()).isEqualTo("ACTIVITY");
        assertThat(logs.get(0).isSuccess()).isTrue();
    }

    @Test
    void rejectWritesAuditLog() throws Exception {
        String admin = login("admin");
        long activityId = createAndSubmit(admin, "P7-COV-审计-驳回");

        String school = login("school");
        mockMvc.perform(post("/api/approvals/" + activityId + "/reject")
                        .header("Authorization", "Bearer " + school)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"remark\":\"P7 审计驳回原因\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        List<AuditLog> logs = auditLogRepository
                .findByActionAndTargetIdOrderByCreatedAtDesc("REJECT_ACTIVITY", activityId);
        assertThat(logs).isNotEmpty();
        assertThat(logs.get(0).getDetail()).contains("P7 审计驳回原因");
    }
}
