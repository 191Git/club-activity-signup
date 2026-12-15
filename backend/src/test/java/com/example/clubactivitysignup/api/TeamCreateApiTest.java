package com.example.clubactivitysignup.api;

import com.example.clubactivitysignup.dto.auth.LoginRequest;
import com.example.clubactivitysignup.entity.Activity;
import com.example.clubactivitysignup.entity.Registration;
import com.example.clubactivitysignup.entity.User;
import com.example.clubactivitysignup.entity.UserRole;
import com.example.clubactivitysignup.repository.ActivityRepository;
import com.example.clubactivitysignup.repository.RegistrationRepository;
import com.example.clubactivitysignup.repository.UserRepository;
import com.example.clubactivitysignup.service.RegistrationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * P15 契约测试：已报名用户发布队伍招募。
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TeamCreateApiTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private ActivityRepository activityRepository;
    @Autowired private RegistrationRepository registrationRepository;
    @Autowired private RegistrationService registrationService;

    private User freshStudent(String tag) {
        String username = "p15" + tag + (System.nanoTime() % 100000000L);
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode("Test@1234"));
        user.setRealName("P15 学生");
        user.setRole(UserRole.STUDENT);
        user.setCreatedAt(LocalDateTime.now());
        return userRepository.save(user);
    }

    private String loginToken(String username) throws Exception {
        String body = objectMapper.writeValueAsString(new LoginRequest(username, "Test@1234"));
        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data").path("token").asText();
    }

    private String createBody(long activityId, String title, int neededCount) {
        return "{\"activityId\":" + activityId
                + ",\"title\":\"" + title + "\""
                + ",\"description\":\"P15 测试招募\""
                + ",\"neededCount\":" + neededCount
                + ",\"contact\":\"QQ 10001\"}";
    }

    @Test
    void anonymousCannotCreateTeam() throws Exception {
        mockMvc.perform(post("/api/teams")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody(1L, "P15 匿名队伍", 4)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(1002));
    }

    @Test
    void notRegisteredUserIsRejected() throws Exception {
        User user = freshStudent("a");
        String token = loginToken(user.getUsername());
        mockMvc.perform(post("/api/teams")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody(1L, "P15 未报名队伍", 4)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("请先报名")));
    }

    @Test
    void registeredStudentCanCreateTeam() throws Exception {
        User user = freshStudent("b");
        registrationService.signup(1L, user.getId(), null);
        String token = loginToken(user.getUsername());

        String body = mockMvc.perform(post("/api/teams")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody(1L, "P15 契约测试队伍", 4)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value("OPEN"))
                .andExpect(jsonPath("$.data.memberCount").value(1))
                .andExpect(jsonPath("$.data.members[0].self").value(true))
                .andExpect(jsonPath("$.data.members[0].captain").value(true))
                .andExpect(jsonPath("$.data.neededCount").value(4))
                .andReturn().getResponse().getContentAsString();
        assertThat(body).contains("匿名同学#");
        assertThat(body.toLowerCase()).doesNotContain("phone");
    }

    @Test
    void finishedActivityCannotCreateTeam() throws Exception {
        User user = freshStudent("c");
        Activity finished = activityRepository.findById(6L).orElseThrow();
        registrationRepository.save(new Registration(finished, user, null));
        String token = loginToken(user.getUsername());

        mockMvc.perform(post("/api/teams")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody(6L, "P15 已结束活动队伍", 4)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("活动已结束")));
    }

    @Test
    void neededCountBelowTwoIsRejected() throws Exception {
        User user = freshStudent("d");
        String token = loginToken(user.getUsername());
        mockMvc.perform(post("/api/teams")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody(1L, "P15 人数非法队伍", 1)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }
}
