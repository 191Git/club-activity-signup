package com.example.clubactivitysignup.api;

import com.example.clubactivitysignup.dto.auth.LoginRequest;
import com.example.clubactivitysignup.entity.User;
import com.example.clubactivitysignup.entity.UserRole;
import com.example.clubactivitysignup.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 第六批契约测试：管理员查看活动完整详情（含审批意见与盖章图片）。
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AdminActivityDetailApiTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private String loginToken(String username) throws Exception {
        String body = objectMapper.writeValueAsString(new LoginRequest(username, "Test@1234"));
        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data").path("token").asText();
    }

    private String createBody(String title) {
        return "{\"title\":\"" + title + "\",\"category\":\"LECTURE\",\"organizer\":\"计算机学院学生会\","
                + "\"location\":\"信息楼 301\",\"startTime\":\"2027-08-01T10:00:00\",\"endTime\":\"2027-08-01T12:00:00\","
                + "\"capacity\":50,\"description\":\"P20 详情验收活动\",\"allowTeam\":true,"
                + "\"college\":\"计算机学院\",\"leaders\":\"李老师\","
                + "\"coverUrl\":\"/uploads/cover.png\",\"stampUrl\":\"/uploads/stamp.png\"}";
    }

    @Test
    void adminSeesPendingActivityFullDetailIncludingApprovalRemark() throws Exception {
        String adminToken = loginToken("admin");
        String schoolToken = loginToken("school");
        String title = "P20 详情验收-" + (System.nanoTime() % 100000);

        String created = mockMvc.perform(post("/api/admin/activities")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content(createBody(title)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(created).path("data").path("id").asLong();

        // 草稿阶段管理员即可查看完整信息
        mockMvc.perform(get("/api/admin/activities/{id}", id)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value(title))
                .andExpect(jsonPath("$.data.stampUrl").value("/uploads/stamp.png"))
                .andExpect(jsonPath("$.data.coverUrl").value("/uploads/cover.png"));

        mockMvc.perform(post("/api/admin/activities/{id}/submit", id)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        // 待审批阶段管理员仍可查看（公开接口看不到）
        mockMvc.perform(get("/api/admin/activities/{id}", id)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.approvalStatus").value("PENDING"));

        mockMvc.perform(post("/api/approvals/{id}/reject", id)
                        .header("Authorization", "Bearer " + schoolToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"remark\":\"请补充活动材料\"}"))
                .andExpect(status().isOk());

        String detail = mockMvc.perform(get("/api/admin/activities/{id}", id)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.approvalRemark").value("请补充活动材料"))
                .andExpect(jsonPath("$.data.stampUrl").value("/uploads/stamp.png"))
                .andReturn().getResponse().getContentAsString();
        assertThat(detail).contains("请补充活动材料");
        assertThat(detail).contains("P20 详情验收活动");

        // 普通学生无权访问管理端详情
        User student = new User();
        String username = "p20stu" + (System.nanoTime() % 100000000L);
        student.setUsername(username);
        student.setPassword(passwordEncoder.encode("Test@1234"));
        student.setRealName("P20 学生");
        student.setRole(UserRole.STUDENT);
        student.setCreatedAt(LocalDateTime.now());
        userRepository.save(student);
        String studentToken = loginToken(username);
        mockMvc.perform(get("/api/admin/activities/{id}", id)
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(1003));
    }
}
