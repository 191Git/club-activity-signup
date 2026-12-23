package com.example.clubactivitysignup.api;

import com.example.clubactivitysignup.dto.auth.LoginRequest;
import com.example.clubactivitysignup.entity.Activity;
import com.example.clubactivitysignup.entity.ActivityAttachment;
import com.example.clubactivitysignup.entity.ActivityCategory;
import com.example.clubactivitysignup.entity.ActivityCelebration;
import com.example.clubactivitysignup.entity.ActivityComment;
import com.example.clubactivitysignup.entity.ActivityEvaluation;
import com.example.clubactivitysignup.entity.ActivityStatus;
import com.example.clubactivitysignup.entity.ActivityWish;
import com.example.clubactivitysignup.entity.ApprovalStatus;
import com.example.clubactivitysignup.entity.CelebrationType;
import com.example.clubactivitysignup.entity.PrivateMessage;
import com.example.clubactivitysignup.entity.Registration;
import com.example.clubactivitysignup.entity.TeamMember;
import com.example.clubactivitysignup.entity.TeamRecruit;
import com.example.clubactivitysignup.entity.User;
import com.example.clubactivitysignup.repository.ActivityAttachmentRepository;
import com.example.clubactivitysignup.repository.ActivityCelebrationRepository;
import com.example.clubactivitysignup.repository.ActivityCommentRepository;
import com.example.clubactivitysignup.repository.ActivityEvaluationRepository;
import com.example.clubactivitysignup.repository.ActivityRepository;
import com.example.clubactivitysignup.repository.ActivityWishRepository;
import com.example.clubactivitysignup.repository.PrivateMessageRepository;
import com.example.clubactivitysignup.repository.RegistrationRepository;
import com.example.clubactivitysignup.repository.TeamMemberRepository;
import com.example.clubactivitysignup.repository.TeamRecruitRepository;
import com.example.clubactivitysignup.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 删除活动时必须清理所有关联数据，避免外键约束导致 500。
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ActivityDeleteApiTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private ActivityRepository activityRepository;
    @Autowired private RegistrationRepository registrationRepository;
    @Autowired private ActivityWishRepository wishRepository;
    @Autowired private ActivityCelebrationRepository celebrationRepository;
    @Autowired private ActivityCommentRepository commentRepository;
    @Autowired private ActivityEvaluationRepository evaluationRepository;
    @Autowired private ActivityAttachmentRepository attachmentRepository;
    @Autowired private TeamRecruitRepository teamRecruitRepository;
    @Autowired private TeamMemberRepository teamMemberRepository;
    @Autowired private PrivateMessageRepository privateMessageRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private EntityManager entityManager;

    private String loginToken(String username) throws Exception {
        String body = objectMapper.writeValueAsString(new LoginRequest(username, "Test@1234"));
        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data").path("token").asText();
    }

    @Test
    void adminDeleteCleansUpAllRelatedRecords() throws Exception {
        User student = userRepository.findByUsername("zhangsan").orElseThrow();
        User admin = userRepository.findByUsername("admin").orElseThrow();

        Activity activity = new Activity();
        activity.setTitle("P22 级联删除测试-" + (System.nanoTime() % 100000));
        activity.setCategory(ActivityCategory.LECTURE);
        activity.setOrganizer("测试社团");
        activity.setLocation("测试地点");
        activity.setStartTime(LocalDateTime.now().plusDays(1));
        activity.setEndTime(LocalDateTime.now().plusDays(1).plusHours(2));
        activity.setCapacity(30);
        activity.setDescription("P22 级联删除测试");
        activity.setStatus(ActivityStatus.NOT_STARTED);
        activity.setApprovalStatus(ApprovalStatus.PUBLISHED);
        activity.setPublishedAt(LocalDateTime.now());
        activity.setAllowTeam(true);
        activity = activityRepository.save(activity);
        Long id = activity.getId();

        registrationRepository.save(new Registration(activity, student, null));
        wishRepository.save(new ActivityWish(activity, student));
        celebrationRepository.save(new ActivityCelebration(activity, student.getId(), CelebrationType.WISH));
        commentRepository.save(new ActivityComment(activity, student, "P22 级联删除评论", false));
        ActivityEvaluation evaluation = new ActivityEvaluation();
        evaluation.setActivityId(id);
        evaluation.setUserId(student.getId());
        evaluation.setRating(5);
        evaluation.setContent("P22 级联删除评价");
        evaluation.setAnonymous(false);
        evaluationRepository.save(evaluation);
        ActivityAttachment attachment = new ActivityAttachment();
        attachment.setActivityId(id);
        attachment.setFileName("p22.jpg");
        attachment.setStoredName("p22-not-exist-" + System.nanoTime() + ".jpg");
        attachment.setFileSize(1L);
        attachment.setContentType("image/jpeg");
        attachment.setUploaderId(admin.getId());
        attachmentRepository.save(attachment);
        TeamRecruit team = new TeamRecruit();
        team.setActivity(activity);
        team.setCaptain(student);
        team.setTitle("P22 级联删除队伍");
        team.setDescription("d");
        team.setNeededCount(3);
        team.setContact("x");
        team = teamRecruitRepository.save(team);
        Long teamId = team.getId();
        teamMemberRepository.save(new TeamMember(team, student));
        privateMessageRepository.save(new PrivateMessage(student, admin, activity, "P22 级联删除私信", null));

        entityManager.flush();
        String adminToken = loginToken("admin");

        mockMvc.perform(delete("/api/admin/activities/{id}", id)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        assertThat(activityRepository.findById(id)).isEmpty();
        assertThat(registrationRepository.countByActivityId(id)).isZero();
        assertThat(wishRepository.countByActivityId(id)).isZero();
        assertThat(celebrationRepository.countByActivityId(id)).isZero();
        assertThat(commentRepository.countByActivityId(id)).isZero();
        assertThat(evaluationRepository.countByActivityId(id)).isZero();
        assertThat(attachmentRepository.findByActivityIdOrderByUploadedAtDesc(id)).isEmpty();
        assertThat(teamRecruitRepository.countByActivityId(id)).isZero();
        assertThat(teamMemberRepository.countByRecruitId(teamId)).isZero();
        assertThat(privateMessageRepository.countByActivityId(id)).isZero();
    }
}
