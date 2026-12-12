package com.example.clubactivitysignup.controller;

import com.example.clubactivitysignup.common.Permissions;
import com.example.clubactivitysignup.config.LoginInterceptor;
import com.example.clubactivitysignup.entity.Activity;
import com.example.clubactivitysignup.entity.ActivityCategory;
import com.example.clubactivitysignup.entity.ActivityStatus;
import com.example.clubactivitysignup.entity.User;
import com.example.clubactivitysignup.service.ActivityService;
import com.example.clubactivitysignup.service.BusinessException;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * 活动表单控制器：新建、修改、删除，以及审批流转动作（提交 / 撤回 / 发布）。
 * <p>所有写操作都要求当前用户是社团管理员。</p>
 */
@Controller
@RequestMapping("/activities")
@Profile("!spa")
public class ActivityController {

    private final ActivityService activityService;

    public ActivityController(ActivityService activityService) {
        this.activityService = activityService;
    }

    @ModelAttribute("categories")
    public ActivityCategory[] categories() {
        return ActivityCategory.values();
    }

    @ModelAttribute("statuses")
    public ActivityStatus[] statuses() {
        return ActivityStatus.values();
    }

    /** 新建活动（保存为草稿，之后提交学校审批）。 */
    @PostMapping
    public String create(@Valid @ModelAttribute("activity") Activity form,
                         BindingResult bindingResult,
                         Model model,
                         HttpSession session,
                         RedirectAttributes redirectAttributes) {
        User user = requireAdmin(session, redirectAttributes, "发布活动");
        if (user == null) {
            return "redirect:/activities";
        }
        validateTimeRange(form, bindingResult);
        if (bindingResult.hasErrors()) {
            model.addAttribute("formMode", "create");
            return "activity-edit";
        }

        Activity saved = activityService.create(form, user);
        redirectAttributes.addFlashAttribute("successMessage",
                "活动「" + saved.getTitle() + "」已保存为草稿，请在「活动管理」中提交学校审批。");
        return "redirect:/manage/activities";
    }

    /** 修改活动。 */
    @PostMapping("/{id}")
    public String update(@PathVariable Long id,
                         @Valid @ModelAttribute("activity") Activity form,
                         BindingResult bindingResult,
                         Model model,
                         HttpSession session,
                         RedirectAttributes redirectAttributes) {
        User user = requireAdmin(session, redirectAttributes, "修改活动");
        if (user == null) {
            return "redirect:/activities";
        }
        validateTimeRange(form, bindingResult);
        if (bindingResult.hasErrors()) {
            form.setId(id);
            model.addAttribute("formMode", "edit");
            return "activity-edit";
        }

        Activity saved = activityService.update(id, form);
        redirectAttributes.addFlashAttribute("successMessage",
                "活动「" + saved.getTitle() + "」的信息已更新。");
        return "redirect:/activities/" + id;
    }

    /** 删除活动（连带删除其报名记录与组队招募）。 */
    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, HttpSession session,
                         RedirectAttributes redirectAttributes) {
        User user = requireAdmin(session, redirectAttributes, "删除活动");
        if (user == null) {
            return "redirect:/activities";
        }
        Activity activity = activityService.findById(id)
                .orElseThrow(() -> new BusinessException("活动不存在或已被删除"));
        String title = activity.getTitle();
        activityService.delete(id);
        redirectAttributes.addFlashAttribute("successMessage",
                "活动「" + title + "」及其报名、组队记录已删除。");
        return "redirect:/manage/activities";
    }

    /** 提交学校审批。 */
    @PostMapping("/{id}/submit")
    public String submit(@PathVariable Long id, HttpSession session,
                         RedirectAttributes redirectAttributes) {
        User user = requireAdmin(session, redirectAttributes, "提交审批");
        if (user == null) {
            return "redirect:/activities";
        }
        Activity activity = activityService.submit(id);
        redirectAttributes.addFlashAttribute("successMessage",
                "活动「" + activity.getTitle() + "」已提交学校审批，等待审批结果。");
        return "redirect:/manage/activities";
    }

    /** 撤回审批申请。 */
    @PostMapping("/{id}/withdraw")
    public String withdraw(@PathVariable Long id, HttpSession session,
                           RedirectAttributes redirectAttributes) {
        User user = requireAdmin(session, redirectAttributes, "撤回审批");
        if (user == null) {
            return "redirect:/activities";
        }
        Activity activity = activityService.withdraw(id);
        redirectAttributes.addFlashAttribute("successMessage",
                "已撤回「" + activity.getTitle() + "」的审批申请，可继续修改。");
        return "redirect:/manage/activities";
    }

    /** 发布上线（学校审批通过后）。 */
    @PostMapping("/{id}/publish")
    public String publish(@PathVariable Long id, HttpSession session,
                          RedirectAttributes redirectAttributes) {
        User user = requireAdmin(session, redirectAttributes, "发布活动");
        if (user == null) {
            return "redirect:/activities";
        }
        Activity activity = activityService.publish(id);
        redirectAttributes.addFlashAttribute("successMessage",
                "活动「" + activity.getTitle() + "」已发布，学生现在可以浏览和报名了。");
        return "redirect:/activities/" + id;
    }

    /** 结束时间必须晚于开始时间。 */
    private void validateTimeRange(Activity activity, BindingResult bindingResult) {
        if (activity.getStartTime() != null && activity.getEndTime() != null
                && !activity.getEndTime().isAfter(activity.getStartTime())) {
            bindingResult.rejectValue("endTime", "timeRange", "结束时间必须晚于开始时间");
        }
    }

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
