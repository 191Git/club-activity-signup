package com.example.clubactivitysignup.api;

import com.example.clubactivitysignup.dto.auth.LoginRequest;
import com.example.clubactivitysignup.dto.social.MessageSendRequest;
import com.example.clubactivitysignup.entity.User;
import com.example.clubactivitysignup.entity.UserRole;
import com.example.clubactivitysignup.repository.UserRepository;
import java.time.LocalDateTime;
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
 * P10 互动子系统契约测试：匿名评论、敏感词、私信限流、撒花状态、举报权限。
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class P10SocialApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    private String login(String username) throws Exception {
        String body = objectMapper.writeValueAsString(new LoginRequest(username, "Test@1234"));
        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data").path("token").asText();
    }

    private String createComment(String token, String content) throws Exception {
        return mockMvc.perform(post("/api/activities/1/comments")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"" + content + "\"}"))
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    void anonymousReadsAnonymousCommentsWithoutUserFields() throws Exception {
        String student = login("zhangsan");
        createComment(student, "P10 匿名留言");

        String body = mockMvc.perform(get("/api/activities/1/comments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn().getResponse().getContentAsString();

        assertThat(body).contains("匿名同学#");
        assertThat(body.toLowerCase()).doesNotContain("userid");
        assertThat(body.toLowerCase()).doesNotContain("username");
        assertThat(body.toLowerCase()).doesNotContain("realname");
        assertThat(body.toLowerCase()).doesNotContain("password");
    }

    @Test
    void loggedInUserCanComment() throws Exception {
        String student = login("zhangsan");
        String body = createComment(student, "P10 正常留言");
        assertThat(body).contains("\"code\":0");
        assertThat(body).contains("\"mine\":true");
        assertThat(body.toLowerCase()).doesNotContain("userid");
    }

    @Test
    void bannedWordIsRejected() throws Exception {
        String student = login("zhangsan");
        mockMvc.perform(post("/api/activities/1/comments")
                        .header("Authorization", "Bearer " + student)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"你这个傻逼\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void anonymousCannotComment() throws Exception {
        mockMvc.perform(post("/api/activities/1/comments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"游客留言\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(1002));
    }

    @Test
    void secondMessageBeforeReplyIsRejected() throws Exception {
        // 用一个全新收件人，避免被历史演示数据影响（当前用户与该收件人之间没有历史消息）
        User peer = new User();
        peer.setUsername("p10peer" + (System.nanoTime() % 100000000L));
        peer.setPassword("x");
        peer.setRealName("P10 收件人");
        peer.setRole(UserRole.STUDENT);
        peer.setCreatedAt(LocalDateTime.now());
        userRepository.save(peer);

        String student = login("zhangsan");
        MessageSendRequest first = new MessageSendRequest(peer.getId(), 1L, "P10 第一条私信");
        mockMvc.perform(post("/api/messages")
                        .header("Authorization", "Bearer " + student)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(first)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        mockMvc.perform(post("/api/messages")
                        .header("Authorization", "Bearer " + student)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new MessageSendRequest(peer.getId(), 1L, "P10 第二条私信"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));

        String conversations = mockMvc.perform(get("/api/messages/conversations")
                        .header("Authorization", "Bearer " + student))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(conversations.toLowerCase()).doesNotContain("userid");
        assertThat(conversations).contains("匿名同学#");
    }

    @Test
    void celebrateRejectedBeforeActivityFinished() throws Exception {
        String student = login("zhangsan");
        mockMvc.perform(post("/api/activities/1/celebrate")
                        .header("Authorization", "Bearer " + student)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"CELEBRATE\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void reportListPermissions() throws Exception {
        mockMvc.perform(get("/api/admin/reports"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(1002));

        String student = login("zhangsan");
        mockMvc.perform(get("/api/admin/reports").header("Authorization", "Bearer " + student))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(1003));

        String admin = login("admin");
        mockMvc.perform(get("/api/admin/reports").header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        String school = login("school");
        mockMvc.perform(get("/api/admin/reports").header("Authorization", "Bearer " + school))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
    }
}
