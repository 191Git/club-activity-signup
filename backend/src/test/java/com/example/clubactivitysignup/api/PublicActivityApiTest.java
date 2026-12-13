package com.example.clubactivitysignup.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 公开活动接口：游客可计浏览数、可读组队列表，且组队 DTO 不含联系方式。
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PublicActivityApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void anonymousCanIncreaseViewCount() throws Exception {
        mockMvc.perform(post("/api/activities/1/view"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
    }

    @Test
    void anonymousCanReadTeamsWithoutContactInfo() throws Exception {
        String body = mockMvc.perform(get("/api/activities/1/teams"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn().getResponse().getContentAsString();

        assertThat(body.toLowerCase()).doesNotContain("phone");
        assertThat(body.toLowerCase()).doesNotContain("password");
        assertThat(body.toLowerCase()).doesNotContain("userid");
        assertThat(body.toLowerCase()).doesNotContain("\"user\"");
    }
}
