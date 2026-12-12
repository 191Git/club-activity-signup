package com.example.clubactivitysignup.controller;

import com.example.clubactivitysignup.common.Permissions;
import com.example.clubactivitysignup.config.LoginInterceptor;
import com.example.clubactivitysignup.entity.Activity;
import com.example.clubactivitysignup.entity.ActivityCategory;
import com.example.clubactivitysignup.entity.ActivityStatus;
import com.example.clubactivitysignup.entity.ApprovalStatus;
import com.example.clubactivitysignup.entity.Registration;
import com.example.clubactivitysignup.entity.User;
import com.example.clubactivitysignup.service.ActivityService;
import com.example.clubactivitysignup.service.BusinessException;
import com.example.clubactivitysignup.service.RegistrationService;
import com.example.clubactivitysignup.service.TeamService;
import jakarta.servlet.http.HttpSession;
import org.springframework.data.domain.Page;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional;

/**
 * 活动页面控制器：学生端浏览、详情预览，以及管理端的活动列表与表单页。
 */
@Controller
@Profile("!spa")
public class ActivityPageController {

    private static final int PAGE_SIZE = 6;

    private final ActivityService activityService;
    private final RegistrationService registrationService;
    private final TeamService teamService;
    private final com.example.clubactivitysignup.service.InteractionService interactionService;

    public ActivityPageController(ActivityService activityService, RegistrationService registrationService,
                                  TeamService teamService,
                                  com.example.clubactivitysignup.service.InteractionService interactionService) {
        this.activityService = activityService;
        this.registrationService = registrationService;
        this.teamService = teamService;
        this.interactionService = interactionService;
    }

    @ModelAttribute("categories")
    public ActivityCategory[] categories() {
        return ActivityCategory.values();
    }

    @ModelAttribute("statuses")
    public ActivityStatus[] statuses() {
        return ActivityStatus.values();
    }

    /** 学生端活动广场：只展示已发布活动。 */
    @GetMapping("/activities")
    public String list(@RequestParam(required = false) String keyword,
                       @RequestParam(required = false) ActivityCategory category,
                       @RequestParam(required = false) ActivityStatus status,
                       @RequestParam(defaultValue = "0") int page,
                       Model model) {
        Page<Activity> result = activityService.searchPublished(keyword, category, status, page, PAGE_SIZE);
        if (result.getTotalPages() > 0 && page >= result.getTotalPages()) {
            result = activityService.searchPublished(keyword, category, status, result.getTotalPages() - 1, PAGE_SIZE);
        }
        model.addAttribute("page", result);
        model.addAttribute("activities", result.getContent());
        model.addAttribute("keyword", keyword);
        model.addAttribute("category", category);
        model.addAttribute("status", status);
        return "activity-list";
    }

    /** 活动详情：学生只能看已发布；管理员与学校审批员可预览未发布。 */
    @GetMapping("/activities/{id}")
    public String detail(@PathVariable Long id, Model model, HttpSession session,
                         RedirectAttributes redirectAttributes) {
        Activity activity = activityService.findById(id)
                .orElseThrow(() -> new BusinessException("活动不存在或已被删除"));
        User currentUser = (User) session.getAttribute(LoginInterceptor.SESSION_USER);
        boolean canPreview = Permissions.canPreviewUnpublished(currentUser);

        if (!activity.isPublished() && !canPreview) {
            throw new BusinessException("该活动尚未发布，暂时无法查看");
        }

        Optional<Registration> mine = (currentUser == null || !activity.isPublished())
                ? Optional.empty()
                : registrationService.findByActivityAndUser(id, currentUser.getId());

        model.addAttribute("activity", activity);
        model.addAttribute("registrations", registrationService.findByActivity(id));
        model.addAttribute("myRegistration", mine.orElse(null));
        model.addAttribute("signedUp", mine.isPresent());
        model.addAttribute("teams", teamService.findByActivity(id));
        model.addAttribute("isAdminView", canPreview);
        model.addAttribute("editAllowed", Permissions.canEditActivity(currentUser, activity));
        model.addAttribute("deleteAllowed", Permissions.canDeleteActivity(currentUser, activity));
        model.addAttribute("comments", interactionService.comments(id));
        model.addAttribute("wished", interactionService.hasWished(id, currentUser == null ? null : currentUser.getId()));
        return "activity-detail";
    }

    /** 发布活动页面：仅社团管理员。 */
    @GetMapping("/activities/new")
    public String createPage(Model model, HttpSession session, RedirectAttributes redirectAttributes) {
        User user = requireAdmin(session, redirectAttributes, "发布活动");
        if (user == null) {
            return "redirect:/activities";
        }
        Activity activity = new Activity();
        activity.setCapacity(50);
        activity.setStatus(ActivityStatus.NOT_STARTED);
        activity.setApprovalStatus(ApprovalStatus.DRAFT);
        model.addAttribute("activity", activity);
        model.addAttribute("formMode", "create");
        return "activity-edit";
    }

    /** 修改活动页面：仅社团管理员，待审批状态不可修改。 */
    @GetMapping("/activities/{id}/edit")
    public String editPage(@PathVariable Long id, Model model, HttpSession session,
                           RedirectAttributes redirectAttributes) {
        User user = requireAdmin(session, redirectAttributes, "修改活动");
        if (user == null) {
            return "redirect:/activities";
        }
        Activity activity = activityService.findById(id)
                .orElseThrow(() -> new BusinessException("活动不存在或已被删除"));
        if (!activity.getApprovalStatus().isEditable()) {
            redirectAttributes.addFlashAttribute("errorMessage", "该活动正在等待学校审批，请先撤回后再修改。");
            return "redirect:/manage/activities";
        }
        model.addAttribute("activity", activity);
        model.addAttribute("formMode", "edit");
        return "activity-edit";
    }

    /** 活动管理：管理员查看全部状态（草稿 / 待审批 / 已驳回 / 已通过 / 已发布）。 */
    @GetMapping("/manage/activities")
    public String manage(@RequestParam(required = false) String keyword,
                         @RequestParam(required = false) ActivityStatus status,
                         @RequestParam(defaultValue = "0") int page,
                         Model model, HttpSession session, RedirectAttributes redirectAttributes) {
        User user = requireAdmin(session, redirectAttributes, "活动管理");
        if (user == null) {
            return "redirect:/activities";
        }
        Page<Activity> result = activityService.searchForManagement(keyword, status, page, 20);
        model.addAttribute("page", result);
        model.addAttribute("activities", result.getContent());
        model.addAttribute("keyword", keyword);
        model.addAttribute("status", status);
        model.addAttribute("pendingCount", activityService.countPending());
        return "manage-activities";
    }

    /** 权限校验：非管理员给出提示并跳转。 */
    private User requireAdmin(HttpSession session, RedirectAttributes redirectAttributes, String action) {
        User user = (User) session.getAttribute(LoginInterceptor.SESSION_USER);
        if (!Permissions.canManageActivity(user)) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "没有权限：" + action + "仅限社团管理员。当前角色："
                            + (user == null ? "未登录" : user.getRole().getLabel()));
            return null;
        }
        return user;
    }
}
