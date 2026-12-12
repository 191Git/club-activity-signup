package com.example.clubactivitysignup.api;

import com.example.clubactivitysignup.dto.auth.LoginRequest;
import com.example.clubactivitysignup.entity.Activity;
import com.example.clubactivitysignup.entity.ActivityCategory;
import com.example.clubactivitysignup.entity.ActivityStatus;
import com.example.clubactivitysignup.entity.ApprovalStatus;
import com.example.clubactivitysignup.entity.Registration;
import com.example.clubactivitysignup.entity.User;
import com.example.clubactivitysignup.entity.UserRole;
import com.example.clubactivitysignup.repository.ActivityRepository;
import com.example.clubactivitysignup.repository.RegistrationRepository;
import com.example.clubactivitysignup.repository.UserRepository;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * P4 后端契约测试：列表分页、详情 404 JSON、报名、重复报名、未登录、越权取消。
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class P4ApiContractTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ActivityRepository activityRepository;

    @Autowired
    private RegistrationRepository registrationRepository;

    @Autowired
    private UserRepository userRepository;

    private String loginAsZhangsan() throws Exception {
        String body = objectMapper.writeValueAsString(new LoginRequest("zhangsan", "Test@1234"));
        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data").path("token").asText();
    }

    private Activity createOpenActivity() {
        Activity activity = new Activity();
        activity.setTitle("P4 契约测试活动");
        activity.setCategory(ActivityCategory.LECTURE);
        activity.setOrganizer("测试社团");
        activity.setLocation("测试楼 101");
        activity.setStartTime(LocalDateTime.now().plusDays(3));
        activity.setEndTime(LocalDateTime.now().plusDays(3).plusHours(2));
        activity.setCapacity(10);
        activity.setStatus(ActivityStatus.NOT_STARTED);
        activity.setApprovalStatus(ApprovalStatus.PUBLISHED);
        activity.setDescription("仅用于集成测试");
        activity.setCreatedAt(LocalDateTime.now());
        return activityRepository.save(activity);
    }

    @Test
    void listReturnsCodeZeroAndPagedContent() throws Exception {
        mockMvc.perform(get("/api/activities").param("page", "0").param("size", "6"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.content").isArray())
                .andExpect(jsonPath("$.data.totalElements").isNumber())
                .andExpect(jsonPath("$.data.totalPages").isNumber())
                .andExpect(jsonPath("$.data.number").value(0));
    }

    @Test
    void detailNotFoundReturnsJsonInsteadOfHtml() throws Exception {
        mockMvc.perform(get("/api/activities/99999999"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value(404))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void anonymousSignupReturns401AndCode1002() throws Exception {
        mockMvc.perform(post("/api/registrations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"activityId\":1}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(1002));
    }

    @Test
    void signupThenDuplicateReturnsBusinessError() throws Exception {
        Activity activity = createOpenActivity();
        String token = loginAsZhangsan();
        String body = "{\"activityId\":" + activity.getId() + ",\"remark\":\"P4 契约测试\"}";

        mockMvc.perform(post("/api/registrations")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.id").isNumber())
                .andExpect(jsonPath("$.data.activityId").value(activity.getId()));

        mockMvc.perform(post("/api/registrations")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("已经报名")));
    }

    @Test
    void cancelOthersRegistrationReturns403AndCode1003() throws Exception {
        Activity activity = createOpenActivity();

        User other = new User("it" + (System.nanoTime() % 1_000_000_000L), "x", "其他用户", null, null, UserRole.STUDENT);
        other = userRepository.save(other);
        Registration othersRegistration = registrationRepository.save(new Registration(activity, other, "别人的报名"));

        String token = loginAsZhangsan();
        mockMvc.perform(delete("/api/registrations/" + othersRegistration.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(1003))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("只能取消本人")));
    }

    @Test
    void mineReturnsArrayForLoggedInUser() throws Exception {
        String token = loginAsZhangsan();
        mockMvc.perform(get("/api/registrations/mine")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data").isArray());
    }
}
