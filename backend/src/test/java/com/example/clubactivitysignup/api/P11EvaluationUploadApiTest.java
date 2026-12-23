package com.example.clubactivitysignup.api;

import com.example.clubactivitysignup.dto.auth.LoginRequest;
import com.example.clubactivitysignup.entity.User;
import com.example.clubactivitysignup.entity.UserRole;
import com.example.clubactivitysignup.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.time.LocalDateTime;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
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

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String login(String username) throws Exception {
        String body = objectMapper.writeValueAsString(new LoginRequest(username, "Test@1234"));
        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data").path("token").asText();
    }

    /** 每个用例创建独立学生，避免被演示库中已存在的评价影响 */
    private String freshStudent() throws Exception {
        String username = "p11u" + (System.nanoTime() % 100000000L);
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode("Test@1234"));
        user.setRealName("P11 学生");
        user.setRole(UserRole.STUDENT);
        user.setCreatedAt(LocalDateTime.now());
        userRepository.save(user);
        return login(username);
    }

    private static String evalBody(int rating, String content) {
        return "{\"rating\":" + rating + ",\"content\":\"" + content + "\",\"isAnonymous\":false}";
    }

    private static byte[] pngBytes(int totalLength) {
        byte[] data = new byte[totalLength];
        byte[] magic = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
        System.arraycopy(magic, 0, data, 0, magic.length);
        return data;
    }

    /** 真实可解码的 2x2 PNG，供正常上传用例使用 */
    private static byte[] realPng() throws IOException {
        BufferedImage image = new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    // ---------------- 评价 ----------------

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
        String token = freshStudent();
        String body = mockMvc.perform(post("/api/activities/6/evaluations")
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
        String token = freshStudent();
        mockMvc.perform(post("/api/activities/6/evaluations")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(evalBody(4, "P11 第一次评价")))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/activities/6/evaluations")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(evalBody(3, "P11 第二次评价")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void bannedWordEvaluationIsRejected() throws Exception {
        String token = freshStudent();
        mockMvc.perform(post("/api/activities/6/evaluations")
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


    @Test
    void unfinishedActivityCannotBeEvaluated() throws Exception {
        String token = freshStudent();
        mockMvc.perform(post("/api/activities/1/evaluations")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(evalBody(5, "未结束活动评价")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("活动未结束")));
    }


    @Test
    void anonymousSeesOtherUsersEvaluations() throws Exception {
        String token = freshStudent();
        String content = "P21 游客可见他人评价-" + (System.nanoTime() % 100000);
        mockMvc.perform(post("/api/activities/6/evaluations")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(evalBody(5, content)))
                .andExpect(status().isOk());

        String body = mockMvc.perform(get("/api/activities/6/evaluations?page=0&size=50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn().getResponse().getContentAsString();
        assertThat(body).contains(content);
        assertThat(body).contains("匿名同学");
        assertThat(body.toLowerCase()).doesNotContain("userid");
        assertThat(body.toLowerCase()).doesNotContain("phone");
        assertThat(body.toLowerCase()).doesNotContain("studentno");
        assertThat(body).doesNotContain("realName");
    }

    // ---------------- 上传 ----------------

    @Test
    void fakeImageWithJpgExtensionIsRejected() throws Exception {
        String token = login("zhangsan");
        MockMultipartFile file = new MockMultipartFile("file", "fake.jpg", "image/jpeg",
                "this is not an image".getBytes());

        mockMvc.perform(multipart("/api/activities/1/attachments").file(file)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void oversizeImageIsRejected() throws Exception {
        String token = login("zhangsan");
        MockMultipartFile file = new MockMultipartFile("file", "big.png", "image/png",
                pngBytes(1024 * 1024 + 1));

        mockMvc.perform(multipart("/api/activities/1/attachments").file(file)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void validPngIsAcceptedAndStored() throws Exception {
        String token = login("zhangsan");
        MockMultipartFile file = new MockMultipartFile("file", "cover.png", "image/png", realPng());

        String body = mockMvc.perform(multipart("/api/activities/1/attachments").file(file)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.url").value(org.hamcrest.Matchers.startsWith("/uploads/")))
                .andReturn().getResponse().getContentAsString();

        String storedName = objectMapper.readTree(body).path("data").path("storedName").asText();
        Path stored = Paths.get(com.example.clubactivitysignup.common.StoragePaths.resolve(
                System.getenv("CLUB_STORAGE_DIR")), storedName);
        assertThat(Files.exists(stored)).isTrue();
        Files.deleteIfExists(stored);
    }

    @Test
    void fakePngWithMagicOnlyIsRejected() throws Exception {
        String token = login("zhangsan");
        MockMultipartFile file = new MockMultipartFile("file", "fake.png", "image/png", pngBytes(64));

        mockMvc.perform(multipart("/api/activities/1/attachments").file(file)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void anonymousCannotUpload() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "cover.png", "image/png", pngBytes(64));

        mockMvc.perform(multipart("/api/activities/1/attachments").file(file))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(1002));
    }
}
