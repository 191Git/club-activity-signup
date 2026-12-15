package com.example.clubactivitysignup.api;

import com.example.clubactivitysignup.dto.auth.LoginRequest;
import com.example.clubactivitysignup.entity.Activity;
import com.example.clubactivitysignup.entity.TeamRecruit;
import com.example.clubactivitysignup.entity.User;
import com.example.clubactivitysignup.entity.UserRole;
import com.example.clubactivitysignup.repository.ActivityRepository;
import com.example.clubactivitysignup.repository.AuditLogRepository;
import com.example.clubactivitysignup.repository.PrivateMessageRepository;
import com.example.clubactivitysignup.repository.RegistrationRepository;
import com.example.clubactivitysignup.repository.TeamRecruitRepository;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * P12 契约测试：组队列表/详情公开、加入联动报名、管理员删队通知与审计。
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class P12UiTeamApiTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private TeamService teamService;
    @Autowired private ActivityRepository activityRepository;
    @Autowired private TeamRecruitRepository teamRecruitRepository;
    @Autowired private RegistrationRepository registrationRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private PrivateMessageRepository privateMessageRepository;
    @Autowired private AuditLogRepository auditLogRepository;

    private String freshStudent(String tag) throws Exception {
        String username = "p12" + tag + (System.nanoTime() % 100000000L);
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode("Test@1234"));
        user.setRealName("P12 学生");
        user.setRole(UserRole.STUDENT);
        user.setCreatedAt(LocalDateTime.now());
        userRepository.save(user);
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
        form.setTitle("P12-队伍-" + System.nanoTime() % 100000);
        form.setDescription("P12 契约测试队伍");
        form.setNeededCount(needed);
        form.setContact("QQ 10001");
        return teamService.create(form, captain);
    }

    @Test
    void publicTeamListAndDetailHideSensitiveFields() throws Exception {
        String body = mockMvc.perform(get("/api/teams"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn().getResponse().getContentAsString();
        assertThat(body.toLowerCase()).doesNotContain("phone");
        assertThat(body.toLowerCase()).doesNotContain("studentid");
        assertThat(body).doesNotContain("realName");
        assertThat(body).doesNotContain("studentNo");
        assertThat(body.toLowerCase()).doesNotContain("password");

        String detail = mockMvc.perform(get("/api/teams/{id}", 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.members").isArray())
                .andReturn().getResponse().getContentAsString();
        assertThat(detail).contains("匿名同学#");
        assertThat(detail.toLowerCase()).doesNotContain("phone");
        assertThat(detail).doesNotContain("realName");
        assertThat(detail).doesNotContain("studentNo");
    }

    @Test
    void anonymousJoinIsRejected() throws Exception {
        mockMvc.perform(post("/api/teams/{id}/join", 1))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(1002));
    }

    @Test
    void firstJoinCreatesRegistrationAndMember() throws Exception {
        String token = freshStudent("a");
        TeamRecruit team = createTeam(userRepository.findById(1L).orElseThrow(), 3);
        long before = registrationRepository.countByActivityId(1L);

        mockMvc.perform(post("/api/teams/{id}/join", team.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.newlyRegistered").value(true))
                .andExpect(jsonPath("$.data.team.memberCount").value(2))
                .andExpect(jsonPath("$.data.registrationCount").value(before + 1));
    }

    @Test
    void duplicateJoinIsRejected() throws Exception {
        String token = freshStudent("b");
        TeamRecruit team = createTeam(userRepository.findById(1L).orElseThrow(), 4);

        mockMvc.perform(post("/api/teams/{id}/join", team.getId()).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/teams/{id}/join", team.getId()).header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void fullTeamRejectsNewMember() throws Exception {
        String tokenA = freshStudent("c");
        String tokenB = freshStudent("d");
        TeamRecruit team = createTeam(userRepository.findById(1L).orElseThrow(), 2);

        mockMvc.perform(post("/api/teams/{id}/join", team.getId()).header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/teams/{id}/join", team.getId()).header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void adminDeletesTeamAndNotifiesMembers() throws Exception {
        String studentToken = freshStudent("e");
        User captain = userRepository.findById(1L).orElseThrow();
        TeamRecruit team = createTeam(captain, 5);
        var memberUser = userRepository.findByUsername("zhangsan").orElseThrow();
        teamService.joinAndRegister(team.getId(), memberUser);

        mockMvc.perform(delete("/api/admin/teams/{id}", team.getId())
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());

        String adminBody = objectMapper.writeValueAsString(new LoginRequest("admin", "Test@1234"));
        String adminResponse = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(adminBody))
                .andReturn().getResponse().getContentAsString();
        String adminToken = objectMapper.readTree(adminResponse).path("data").path("token").asText();

        mockMvc.perform(delete("/api/admin/teams/{id}", team.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        assertThat(teamRecruitRepository.findById(team.getId())).isEmpty();
        assertThat(auditLogRepository.findByActionAndTargetIdOrderByCreatedAtDesc("HANDLE_DELETE_TEAM", team.getId()))
                .isNotEmpty();
        assertThat(privateMessageRepository.findAllForUser(memberUser.getId()))
                .anyMatch(message -> message.getContent().contains("重新组队"));
    }

    @Test
    void systemNotificationNicknameIsNotAnonymous() throws Exception {
        User captain = userRepository.findById(1L).orElseThrow();
        TeamRecruit team = createTeam(captain, 5);
        User zhang = userRepository.findByUsername("zhangsan").orElseThrow();
        teamService.joinAndRegister(team.getId(), zhang);

        String zhangToken = loginToken("zhangsan");
        String adminToken = loginToken("admin");

        mockMvc.perform(delete("/api/admin/teams/{id}", team.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        String conversations = mockMvc.perform(get("/api/messages/conversations")
                        .header("Authorization", "Bearer " + zhangToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        tools.jackson.databind.JsonNode convArray = objectMapper.readTree(conversations).path("data");
        boolean systemFound = false;
        for (tools.jackson.databind.JsonNode item : convArray) {
            if (item.path("system").asBoolean(false)) {
                systemFound = true;
                assertThat(item.path("nickname").asText()).isEqualTo("系统通知");
            }
        }
        assertThat(systemFound).isTrue();

        String messages = mockMvc.perform(get("/api/messages/1")
                        .header("Authorization", "Bearer " + zhangToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        tools.jackson.databind.JsonNode msgArray = objectMapper.readTree(messages).path("data");
        tools.jackson.databind.JsonNode last = msgArray.get(msgArray.size() - 1);
        assertThat(last.path("system").asBoolean(false)).isTrue();
        assertThat(last.path("nickname").asText()).isEqualTo("系统通知");
        assertThat(last.path("content").asText()).contains("重新组队");
        assertThat(last.path("nickname").asText()).doesNotContain("匿名同学#");

        String send = mockMvc.perform(post("/api/messages")
                        .header("Authorization", "Bearer " + zhangToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"toUserId\":1,\"content\":\"P14 普通私信\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(objectMapper.readTree(send).path("data").path("nickname").asText()).startsWith("匿名同学#");
        assertThat(objectMapper.readTree(send).path("data").path("system").asBoolean(false)).isFalse();
    }


    @Test
    void teamDetailReturnsContactAndOwnershipFlags() throws Exception {
        User captain = freshUserForPick("cap");
        TeamRecruit team = createTeam(captain, 4);
        User member = freshUserForPick("mem");
        teamService.joinAndRegister(team.getId(), member);

        String captainToken = loginToken(captain.getUsername());
        String memberToken = loginToken(member.getUsername());

        String captainView = mockMvc.perform(get("/api/teams/{id}", team.getId())
                        .header("Authorization", "Bearer " + captainToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.mine").value(true))
                .andExpect(jsonPath("$.data.joined").value(true))
                .andExpect(jsonPath("$.data.contact").value("QQ 10001"))
                .andReturn().getResponse().getContentAsString();
        assertThat(captainView).contains("匿名同学#");

        mockMvc.perform(get("/api/teams/{id}", team.getId())
                        .header("Authorization", "Bearer " + memberToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.mine").value(false))
                .andExpect(jsonPath("$.data.joined").value(true))
                .andExpect(jsonPath("$.data.contact").value("QQ 10001"));

        mockMvc.perform(get("/api/teams/{id}", team.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.mine").value(false))
                .andExpect(jsonPath("$.data.joined").value(false))
                .andExpect(jsonPath("$.data.contact").value("QQ 10001"));

        String list = mockMvc.perform(get("/api/teams").header("Authorization", "Bearer " + captainToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(list).contains("\"mine\":true");
    }

    private User freshUserForPick(String tag) {
        String username = "p12" + tag + (System.nanoTime() % 100000000L);
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode("Test@1234"));
        user.setRealName("P12 归属测试");
        user.setRole(UserRole.STUDENT);
        user.setCreatedAt(LocalDateTime.now());
        return userRepository.save(user);
    }


    @Test
    void staffSeesRealMemberInfoWhileStudentsStayAnonymous() throws Exception {
        User captain = freshUserForPick("scap");
        TeamRecruit team = createTeam(captain, 3);
        User member = freshUserForPick("smem");
        member.setStudentNo("S" + (System.nanoTime() % 1000000));
        member.setPhone("13800001234");
        member = userRepository.save(member);
        teamService.joinAndRegister(team.getId(), member);

        String adminToken = loginToken("admin");
        String adminView = mockMvc.perform(get("/api/teams/{id}", team.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        tools.jackson.databind.JsonNode adminMembers = objectMapper.readTree(adminView).path("data").path("members");
        boolean found = false;
        for (tools.jackson.databind.JsonNode item : adminMembers) {
            if (item.path("peerRef").asLong() == member.getId()) {
                found = true;
                assertThat(item.path("realName").asText()).isEqualTo("P12 归属测试");
                assertThat(item.path("studentNo").asText()).isEqualTo(member.getStudentNo());
                assertThat(item.path("phone").asText()).isEqualTo("13800001234");
            }
        }
        assertThat(found).isTrue();

        String studentToken = freshStudent("viewer");
        String studentView = mockMvc.perform(get("/api/teams/{id}", team.getId())
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(studentView).doesNotContain("realName");
        assertThat(studentView).doesNotContain("studentNo");
        assertThat(studentView).doesNotContain("phone");
        assertThat(studentView).doesNotContain("13800001234");
        assertThat(studentView).doesNotContain(member.getStudentNo());

        mockMvc.perform(get("/api/teams/{id}", team.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.members[0].realName").doesNotExist())
                .andExpect(jsonPath("$.data.members[0].studentNo").doesNotExist())
                .andExpect(jsonPath("$.data.members[0].phone").doesNotExist());
    }

    private String loginToken(String username) throws Exception {
        String body = objectMapper.writeValueAsString(new LoginRequest(username, "Test@1234"));
        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data").path("token").asText();
    }

}
