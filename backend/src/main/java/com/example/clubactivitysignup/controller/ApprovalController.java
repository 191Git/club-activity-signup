package com.example.clubactivitysignup.controller;

import com.example.clubactivitysignup.common.Permissions;
import com.example.clubactivitysignup.config.LoginInterceptor;
import com.example.clubactivitysignup.entity.Activity;
import com.example.clubactivitysignup.entity.User;
import com.example.clubactivitysignup.service.ActivityService;
import jakarta.servlet.http.HttpSession;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * 学校审批中心：社团管理员提交活动后，由学校审批员决定通过或驳回。
 * <p>审批员只做审批，不修改活动内容。</p>
 */
@Controller
@RequestMapping("/approvals")
@Profile("!spa")
public class ApprovalController {

    private final ActivityService activityService;

    public ApprovalController(ActivityService activityService) {
        this.activityService = activityService;
    }

    /** 审批中心首页：待审批 + 已处理。 */
    @GetMapping
    public String index(Model model, HttpSession session, RedirectAttributes redirectAttributes) {
        if (!requireSchool(session, redirectAttributes)) {
            return "redirect:/activities";
        }
        model.addAttribute("pendingList", activityService.findPending());
        model.addAttribute("processedList", activityService.findProcessed());
        return "approvals";
    }

    /** 审批通过。 */
    @PostMapping("/{id}/approve")
    public String approve(@PathVariable Long id,
                          @RequestParam(required = false) String remark,
                          HttpSession session,
                          RedirectAttributes redirectAttributes) {
        if (!requireSchool(session, redirectAttributes)) {
            return "redirect:/activities";
        }
        try {
            Activity activity = activityService.approve(id, remark);
            redirectAttributes.addFlashAttribute("successMessage",
                    "已通过「" + activity.getTitle() + "」的审批，等待社团管理员发布。");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/approvals";
    }

    /** 驳回（必须填写原因）。 */
    @PostMapping("/{id}/reject")
    public String reject(@PathVariable Long id,
                         @RequestParam(required = false) String remark,
                         HttpSession session,
                         RedirectAttributes redirectAttributes) {
        if (!requireSchool(session, redirectAttributes)) {
            return "redirect:/activities";
        }
        if (remark == null || remark.isBlank()) {
            redirectAttributes.addFlashAttribute("errorMessage", "驳回时必须填写原因，便于社团修改后重新提交。");
            return "redirect:/approvals";
        }
        try {
            Activity activity = activityService.reject(id, remark);
            redirectAttributes.addFlashAttribute("successMessage",
                    "已驳回「" + activity.getTitle() + "」，原因：以审批意见为准。");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/approvals";
    }

    private boolean requireSchool(HttpSession session, RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute(LoginInterceptor.SESSION_USER);
        if (!Permissions.canApproveActivity(user)) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "没有权限：审批中心仅限学校审批员访问。当前角色："
                            + (user == null ? "未登录" : user.getRole().getLabel()));
            return false;
        }
        return true;
    }
}
