package com.example.clubactivitysignup.api;

import com.example.clubactivitysignup.dto.auth.LoginRequest;
import com.example.clubactivitysignup.entity.Activity;
import com.example.clubactivitysignup.entity.TeamRecruit;
import com.example.clubactivitysignup.entity.User;
import com.example.clubactivitysignup.entity.UserRole;
import com.example.clubactivitysignup.repository.ActivityRepository;
import com.example.clubactivitysignup.repository.UserRepository;
import com.example.clubactivitysignup.service.TeamService;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 第六批契约测试：队员退出队伍 / 队长删除自己的队伍。
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TeamMembershipApiTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private TeamService teamService;
    @Autowired private ActivityRepository activityRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private User freshUser(String tag) {
        String username = "p17" + tag + (System.nanoTime() % 100000000L);
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode("Test@1234"));
        user.setRealName("P17 成员");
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

    private TeamRecruit createTeam(User captain, int needed) {
        Activity activity = activityRepository.findById(1L).orElseThrow();
        TeamRecruit form = new TeamRecruit();
        form.setActivity(activity);
        form.setTitle("P17-队伍-" + System.nanoTime() % 100000);
        form.setDescription("P17 队伍");
        form.setNeededCount(needed);
        form.setContact("QQ 20002");
        return teamService.create(form, captain);
    }

    @Test
    void memberLeaveTurnsFullTeamBackToOpen() throws Exception {
        User captain = freshUser("cap");
        TeamRecruit team = createTeam(captain, 2);
        User member = freshUser("mem");
        teamService.joinAndRegister(team.getId(), member);
        String memberToken = loginToken(member.getUsername());

        mockMvc.perform(post("/api/teams/{id}/leave", team.getId())
                        .header("Authorization", "Bearer " + memberToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.message").value("已退出队伍"));

        mockMvc.perform(get("/api/teams/{id}", team.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("OPEN"))
                .andExpect(jsonPath("$.data.memberCount").value(1))
                .andExpect(jsonPath("$.data.remaining").value(1));
    }

    @Test
    void captainCannotLeaveOwnTeam() throws Exception {
        User captain = freshUser("cap2");
        TeamRecruit team = createTeam(captain, 3);
        String token = loginToken(captain.getUsername());
        mockMvc.perform(post("/api/teams/{id}/leave", team.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("队长不能退出")));
    }

    @Test
    void captainDeletesOwnTeam() throws Exception {
        User captain = freshUser("cap3");
        TeamRecruit team = createTeam(captain, 3);
        String token = loginToken(captain.getUsername());
        mockMvc.perform(delete("/api/teams/{id}/mine", team.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.message").value("已删除队伍"));
        mockMvc.perform(get("/api/teams/{id}", team.getId()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void nonCaptainCannotDeleteTeam() throws Exception {
        User captain = freshUser("cap4");
        TeamRecruit team = createTeam(captain, 3);
        User other = freshUser("other");
        String otherToken = loginToken(other.getUsername());
        mockMvc.perform(delete("/api/teams/{id}/mine", team.getId())
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("只能删除自己发布的招募")));
    }

    @Test
    void anonymousLeaveAndDeleteAreRejected() throws Exception {
        mockMvc.perform(post("/api/teams/{id}/leave", 1))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(1002));
        mockMvc.perform(delete("/api/teams/{id}/mine", 1))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(1002));
    }
}
