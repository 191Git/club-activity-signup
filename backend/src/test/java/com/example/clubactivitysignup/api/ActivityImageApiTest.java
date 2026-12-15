package com.example.clubactivitysignup.api;

import com.example.clubactivitysignup.dto.auth.LoginRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 第六批契约测试：通用图片上传 + 活动背景图 / 盖章图片。
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ActivityImageApiTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    private static byte[] realPng() throws Exception {
        BufferedImage image = new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    private String loginToken(String username) throws Exception {
        String body = objectMapper.writeValueAsString(new LoginRequest(username, "Test@1234"));
        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data").path("token").asText();
    }

    private String activityJson(String title, String coverUrl, String stampUrl) {
        return "{\"title\":\"" + title + "\",\"category\":\"LECTURE\",\"organizer\":\"计算机学院学生会\","
                + "\"location\":\"信息楼 301\",\"startTime\":\"2027-05-01T10:00:00\",\"endTime\":\"2027-05-01T12:00:00\","
                + "\"capacity\":40,\"description\":\"P18 图片验收活动\",\"allowTeam\":true,"
                + "\"college\":\"计算机学院\",\"leaders\":\"李老师\","
                + "\"coverUrl\":\"" + coverUrl + "\",\"stampUrl\":\"" + stampUrl + "\"}";
    }

    @Test
    void uploadImageReturnsUploadsUrl() throws Exception {
        String adminToken = loginToken("admin");
        byte[] png = realPng();
        mockMvc.perform(multipart("/api/uploads/image")
                        .file(new MockMultipartFile("file", "cover.png", "image/png", png))
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.url").value(org.hamcrest.Matchers.startsWith("/uploads/")))
                .andExpect(jsonPath("$.data.storedName").value(org.hamcrest.Matchers.endsWith(".png")))
                .andExpect(jsonPath("$.data.fileSize").value(png.length));
    }

    @Test
    void fakeJpgUploadIsRejectedByMagicBytes() throws Exception {
        String adminToken = loginToken("admin");
        mockMvc.perform(multipart("/api/uploads/image")
                        .file(new MockMultipartFile("file", "fake.jpg", "image/jpeg", "not-a-real-image".getBytes()))
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void anonymousUploadIsRejected() throws Exception {
        mockMvc.perform(multipart("/api/uploads/image")
                        .file(new MockMultipartFile("file", "cover.png", "image/png", realPng())))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(1002));
    }

    @Test
    void nonUploadsUrlIsRejected() throws Exception {
        String adminToken = loginToken("admin");
        mockMvc.perform(post("/api/admin/activities")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(activityJson("P18 非法地址-" + System.nanoTime() % 100000, "http://evil.example/x.png", "/uploads/stamp.png")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("地址不合法")));
    }

    @Test
    void activityImagesFlowThroughApprovalCenterAndPublicPages() throws Exception {
        String adminToken = loginToken("admin");
        String schoolToken = loginToken("school");
        String title = "P18 图片验收活动-" + (System.nanoTime() % 100000);

        String created = mockMvc.perform(post("/api/admin/activities")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(activityJson(title, "/uploads/cover.png", "/uploads/stamp.png")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.coverUrl").value("/uploads/cover.png"))
                .andExpect(jsonPath("$.data.stampUrl").value("/uploads/stamp.png"))
                .andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(created).path("data").path("id").asLong();

        mockMvc.perform(post("/api/admin/activities/{id}/submit", id)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        String pending = mockMvc.perform(get("/api/approvals/pending")
                        .header("Authorization", "Bearer " + schoolToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        boolean inPending = false;
        for (JsonNode item : objectMapper.readTree(pending).path("data")) {
            if (item.path("id").asLong() == id) {
                inPending = true;
                assertThat(item.path("stampUrl").asText()).isEqualTo("/uploads/stamp.png");
                assertThat(item.path("coverUrl").asText()).isEqualTo("/uploads/cover.png");
            }
        }
        assertThat(inPending).isTrue();

        mockMvc.perform(post("/api/approvals/{id}/approve", id)
                        .header("Authorization", "Bearer " + schoolToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"remark\":\"P18 图片审批通过\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/admin/activities/{id}/publish", id)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        String detail = mockMvc.perform(get("/api/activities/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.coverUrl").value("/uploads/cover.png"))
                .andExpect(jsonPath("$.data.stampUrl").value("/uploads/stamp.png"))
                .andReturn().getResponse().getContentAsString();
        assertThat(detail).contains("/uploads/stamp.png");

        String list = mockMvc.perform(get("/api/activities?size=50"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        boolean inList = false;
        for (JsonNode item : objectMapper.readTree(list).path("data").path("content")) {
            if (item.path("id").asLong() == id) {
                inList = true;
                assertThat(item.path("coverUrl").asText()).isEqualTo("/uploads/cover.png");
            }
        }
        assertThat(inList).isTrue();
    }
}
