package com.example.clubactivitysignup.service;

import com.example.clubactivitysignup.entity.Activity;
import com.example.clubactivitysignup.entity.ActivityCategory;
import com.example.clubactivitysignup.entity.ActivityComment;
import com.example.clubactivitysignup.entity.ActivityStatus;
import com.example.clubactivitysignup.entity.ApprovalStatus;
import com.example.clubactivitysignup.entity.Registration;
import com.example.clubactivitysignup.entity.TeamMember;
import com.example.clubactivitysignup.entity.TeamRecruit;
import com.example.clubactivitysignup.entity.TeamStatus;
import com.example.clubactivitysignup.entity.User;
import com.example.clubactivitysignup.entity.UserRole;
import com.example.clubactivitysignup.repository.ActivityRepository;
import com.example.clubactivitysignup.repository.RegistrationRepository;
import com.example.clubactivitysignup.repository.TeamRecruitRepository;
import com.example.clubactivitysignup.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.EntityManager;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Service 层覆盖率测试（P7）：组队、互动、用户、活动状态流转、报名。
 * <p>真实 Spring 上下文 + 真实 MySQL，@Transactional 回滚；数据统一 P7-COV- 前缀。</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ServiceCoverageTest {

    @Autowired
    private ActivityService activityService;
    @Autowired
    private RegistrationService registrationService;
    @Autowired
    private TeamService teamService;
    @Autowired
    private InteractionService interactionService;
    @Autowired
    private UserService userService;
    @Autowired
    private ActivityRepository activityRepository;
    @Autowired
    private RegistrationRepository registrationRepository;
    @Autowired
    private TeamRecruitRepository teamRecruitRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private EntityManager entityManager;

    private User user(String username) {
        return userRepository.findByUsername(username).orElseThrow();
    }

    private Activity newForm(String suffix) {
        Activity form = new Activity();
        form.setTitle("P7-COV-" + suffix);
        form.setCategory(ActivityCategory.LECTURE);
        form.setOrganizer("P7 测试社团");
        form.setLocation("测试楼 101");
        form.setStartTime(LocalDateTime.now().plusDays(3));
        form.setEndTime(LocalDateTime.now().plusDays(3).plusHours(2));
        form.setCapacity(20);
        form.setStatus(ActivityStatus.NOT_STARTED);
        form.setDescription("P7-COV 覆盖率测试数据");
        form.setAllowTeam(true);
        return form;
    }

    private Activity createDraft(String suffix) {
        return activityService.create(newForm(suffix), user("admin"));
    }

    private Activity publishActivity(String suffix) {
        Activity created = createDraft(suffix);
        activityService.submit(created.getId());
        activityService.approve(created.getId(), "P7-COV 通过");
        return activityService.publish(created.getId());
    }

    private TeamRecruit newRecruit(Activity activity, User captain, int needed, String title) {
        TeamRecruit form = new TeamRecruit();
        form.setActivity(activity);
        form.setTitle(title);
        form.setDescription("P7-COV 组队说明");
        form.setNeededCount(needed);
        form.setContact("QQ 10001");
        return teamService.create(form, captain);
    }

    // ---------------- 活动状态机 ----------------

    @Test
    void activityStateMachineAndQueries() {
        Activity created = createDraft("life");
        assertThat(created.getApprovalStatus()).isEqualTo(ApprovalStatus.DRAFT);

        Activity updateForm = newForm("life-updated");
        updateForm.setTitle("P7-COV-life-updated");
        Activity updated = activityService.update(created.getId(), updateForm);
        assertThat(updated.getTitle()).isEqualTo("P7-COV-life-updated");

        assertThat(activityService.submit(created.getId()).getApprovalStatus()).isEqualTo(ApprovalStatus.PENDING);
        assertThatThrownBy(() -> activityService.submit(created.getId())).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> activityService.update(created.getId(), updateForm))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> activityService.delete(created.getId())).isInstanceOf(BusinessException.class);
        assertThat(activityService.withdraw(created.getId()).getApprovalStatus()).isEqualTo(ApprovalStatus.DRAFT);

        activityService.submit(created.getId());
        assertThat(activityService.approve(created.getId(), "同意").getApprovalStatus())
                .isEqualTo(ApprovalStatus.APPROVED);
        assertThatThrownBy(() -> activityService.approve(created.getId(), "重复"))
                .isInstanceOf(BusinessException.class);

        Activity published = activityService.publish(created.getId());
        assertThat(published.getApprovalStatus()).isEqualTo(ApprovalStatus.PUBLISHED);
        assertThatThrownBy(() -> activityService.publish(created.getId())).isInstanceOf(BusinessException.class);

        assertThat(activityService.upcoming(20)).anyMatch(item -> item.getId().equals(created.getId()));
        assertThat(activityService.ongoingSignups(20)).anyMatch(item -> item.getId().equals(created.getId()));
        activityService.pastActivities(20);
        assertThat(activityService.countPublished()).isGreaterThan(0);
        assertThat(activityService.countOpenPublished()).isGreaterThan(0);
        assertThat(activityService.countPending()).isGreaterThanOrEqualTo(0);
        assertThat(activityService.countAllForManagement()).isGreaterThan(0);
        assertThat(activityService.findAllForManagement()).isNotEmpty();

        int before = activityService.findById(created.getId()).orElseThrow().getViewCount();
        activityService.addView(created.getId());
        entityManager.flush();
        entityManager.clear();
        assertThat(activityService.findById(created.getId()).orElseThrow().getViewCount()).isEqualTo(before + 1);
        assertThat(activityService.fillRegisteredCount(created)).isNotNull();

        assertThatThrownBy(() -> activityService.findById(99999999L).orElseThrow())
                .isInstanceOf(java.util.NoSuchElementException.class);
    }

    @Test
    void activityRejectAndDeleteBranches() {
        Activity rejected = createDraft("reject");
        activityService.submit(rejected.getId());
        Activity afterReject = activityService.reject(rejected.getId(), "内容不完整");
        assertThat(afterReject.getApprovalStatus()).isEqualTo(ApprovalStatus.REJECTED);
        assertThat(afterReject.getApprovalRemark()).contains("内容不完整");
        assertThatThrownBy(() -> activityService.reject(rejected.getId(), "重复"))
                .isInstanceOf(BusinessException.class);

        // REJECTED 可重新提交
        activityService.submit(rejected.getId());
        activityService.withdraw(rejected.getId());
        activityService.submit(rejected.getId());
        activityService.approve(rejected.getId(), null);
        activityService.publish(rejected.getId());
        activityService.delete(rejected.getId());
        assertThat(activityRepository.findById(rejected.getId())).isEmpty();

        assertThatThrownBy(() -> activityService.delete(99999999L)).isInstanceOf(BusinessException.class);
    }

    // ---------------- 报名 ----------------

    @Test
    void registrationServiceCoverage() {
        Activity activity = publishActivity("reg");
        User student = user("zhangsan");
        User other = user("lisi");

        long before = registrationService.countByUser(student.getId());
        Registration registration = registrationService.signup(activity.getId(), student.getId(), "P7-COV 备注");
        assertThat(registration.getId()).isNotNull();
        assertThat(registrationService.countByUser(student.getId())).isEqualTo(before + 1);
        assertThat(registrationService.exists(activity.getId(), student.getId())).isTrue();
        assertThat(registrationService.findByActivityAndUser(activity.getId(), student.getId())).isPresent();
        assertThat(registrationService.findByUser(student.getId())).isNotEmpty();
        assertThat(registrationService.findByActivity(activity.getId())).isNotEmpty();

        assertThatThrownBy(() -> registrationService.signup(activity.getId(), student.getId(), null))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> registrationService.cancel(registration.getId(), other.getId(), false))
                .isInstanceOf(BusinessException.class);

        Registration cancelled = registrationService.cancel(registration.getId(), student.getId(), false);
        assertThat(cancelled.getId()).isEqualTo(registration.getId());
        assertThat(registrationService.findByActivityAndUser(activity.getId(), student.getId())).isEmpty();
        assertThat(registrationService.exists(activity.getId(), student.getId())).isFalse();
        assertThatThrownBy(() -> registrationService.cancel(registration.getId(), student.getId(), false))
                .isInstanceOf(BusinessException.class);
        assertThat(registrationService.exists(null, student.getId())).isFalse();
        assertThat(registrationService.exists(activity.getId(), null)).isFalse();
        assertThat(registrationService.findByActivityAndUser(null, student.getId())).isEmpty();
        assertThat(registrationService.findByActivityAndUser(activity.getId(), null)).isEmpty();
    }

    // ---------------- 组队 ----------------

    @Test
    void teamServiceCoverage() {
        Activity activity = publishActivity("team");
        User captain = user("lisi");
        User member = user("wangwu");
        User outsider = user("zhaoliu");

        TeamRecruit created = newRecruit(activity, captain, 2, "P7-COV-组队招募");
        assertThat(created.getMemberCount()).isEqualTo(1);
        assertThat(created.getStatus()).isEqualTo(TeamStatus.OPEN);

        assertThat(teamService.list(0, 10).getContent()).isNotEmpty();
        assertThat(teamService.findByActivity(activity.getId())).isNotEmpty();
        assertThat(teamService.findByCaptain(captain.getId())).isNotEmpty();
        assertThat(teamService.findById(created.getId())).isPresent();
        assertThat(teamService.members(created.getId())).hasSize(1);
        assertThat(teamService.isMember(created.getId(), captain.getId())).isTrue();
        assertThat(teamService.countOpen()).isGreaterThan(0);

        TeamRecruit joined = teamService.join(created.getId(), member);
        assertThat(joined.getMemberCount()).isEqualTo(2);
        assertThat(joined.getStatus()).isEqualTo(TeamStatus.FULL);
        assertThatThrownBy(() -> teamService.join(created.getId(), member)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> teamService.join(created.getId(), outsider)).isInstanceOf(BusinessException.class);

        TeamRecruit left = teamService.leave(created.getId(), member);
        assertThat(left.getMemberCount()).isEqualTo(1);
        assertThatThrownBy(() -> teamService.leave(created.getId(), captain)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> teamService.leave(created.getId(), outsider)).isInstanceOf(BusinessException.class);

        TeamRecruit second = newRecruit(activity, captain, 3, "P7-COV-关闭招募");
        assertThatThrownBy(() -> teamService.close(second.getId(), outsider, false))
                .isInstanceOf(BusinessException.class);
        assertThat(teamService.close(second.getId(), captain, false).getStatus()).isEqualTo(TeamStatus.CLOSED);
        assertThatThrownBy(() -> teamService.join(second.getId(), outsider)).isInstanceOf(BusinessException.class);

        assertThatThrownBy(() -> teamService.delete(second.getId(), outsider, false))
                .isInstanceOf(BusinessException.class);
        teamService.delete(second.getId(), captain, false);
        assertThat(teamRecruitRepository.findById(second.getId())).isEmpty();
        // 管理员可关闭/删除他人招募
        TeamRecruit third = newRecruit(activity, captain, 4, "P7-COV-管理员操作");
        teamService.close(third.getId(), user("admin"), true);
        teamService.delete(third.getId(), user("admin"), true);
        assertThat(teamService.findById(null)).isEmpty();
        assertThat(teamService.isMember(null, null)).isFalse();
    }

    // ---------------- 互动 ----------------

    @Test
    void interactionServiceCoverage() {
        Activity activity = publishActivity("wish");
        User student = user("zhangsan");
        User admin = user("admin");

        assertThat(interactionService.hasWished(activity.getId(), student.getId())).isFalse();
        assertThat(interactionService.toggleWish(activity.getId(), student)).isTrue();
        assertThat(interactionService.wishCount(activity.getId())).isEqualTo(1);
        assertThat(interactionService.hasWished(activity.getId(), student.getId())).isTrue();
        assertThat(interactionService.toggleWish(activity.getId(), student)).isFalse();
        assertThat(interactionService.wishCount(activity.getId())).isZero();
        assertThatThrownBy(() -> interactionService.toggleWish(99999999L, student))
                .isInstanceOf(BusinessException.class);

        assertThatThrownBy(() -> interactionService.addComment(activity.getId(), student, "   "))
                .isInstanceOf(BusinessException.class);
        ActivityComment byStudent = interactionService.addComment(activity.getId(), student, "P7-COV 学生提问");
        assertThat(byStudent.isStaff()).isFalse();
        ActivityComment byAdmin = interactionService.addComment(activity.getId(), admin, "P7-COV 官方回复");
        assertThat(byAdmin.isStaff()).isTrue();
        assertThat(interactionService.comments(activity.getId())).hasSizeGreaterThanOrEqualTo(2);
        assertThat(interactionService.commentCount(activity.getId())).isGreaterThanOrEqualTo(2);
        assertThat(interactionService.hasWished(activity.getId(), null)).isFalse();
        assertThatThrownBy(() -> interactionService.addComment(99999999L, student, "x"))
                .isInstanceOf(BusinessException.class);
    }

    // ---------------- 用户 ----------------

    @Test
    void userServiceCoverage() {
        String username = "P7COV" + (System.nanoTime() % 100_000_000L);
        User form = new User(username, "Test@1234", "P7 覆盖率", null, null, UserRole.STUDENT);

        User saved = userService.register(form);
        assertThat(saved.getId()).isNotNull();
        assertThat(userService.findById(saved.getId())).isPresent();
        assertThat(userService.findByUsername(username)).isPresent();
        assertThat(userService.login(username, "Test@1234")).isPresent();
        assertThat(userService.login(username, "wrong")).isEmpty();
        assertThat(userService.login("", "")).isEmpty();
        assertThat(userService.countAll()).isGreaterThan(0);
        assertThat(userService.findAll()).isNotEmpty();
        assertThatThrownBy(() -> userService.register(form)).isInstanceOf(BusinessException.class);
        assertThat(userService.findById(null)).isEmpty();
    }
}
