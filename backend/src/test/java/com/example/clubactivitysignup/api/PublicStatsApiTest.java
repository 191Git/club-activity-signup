package com.example.clubactivitysignup.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 门户首页公开统计：匿名可读、只返回计数、响应不含 password。
 */
@SpringBootTest
@AutoConfigureMockMvc
class PublicStatsApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void anonymousCanReadPublicStatsWithoutPassword() throws Exception {
        String body = mockMvc.perform(get("/api/stats/public"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.activityCount").isNumber())
                .andExpect(jsonPath("$.data.openActivityCount").isNumber())
                .andExpect(jsonPath("$.data.registrationCount").isNumber())
                .andExpect(jsonPath("$.data.teamCount").isNumber())
                .andReturn().getResponse().getContentAsString();

        assertThat(body.toLowerCase()).doesNotContain("password");
    }
}
