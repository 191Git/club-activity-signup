package com.example.clubactivitysignup.controller;

import com.example.clubactivitysignup.common.Permissions;
import com.example.clubactivitysignup.config.LoginInterceptor;
import com.example.clubactivitysignup.entity.ActivityComment;
import com.example.clubactivitysignup.entity.User;
import com.example.clubactivitysignup.service.InteractionService;
import com.example.clubactivitysignup.service.ActivityService;
import com.example.clubactivitysignup.entity.Activity;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Map;

/**
 * 活动互动控制器：期待（想看）、讨论区留言、浏览计数。
 */
@Controller
public class InteractionController {

    private final InteractionService interactionService;
    private final ActivityService activityService;

    public InteractionController(InteractionService interactionService, ActivityService activityService) {
        this.interactionService = interactionService;
        this.activityService = activityService;
    }

    /** 期待 / 取消期待。 */
    @PostMapping("/activities/{id}/wish")
    public String wish(@PathVariable Long id, HttpSession session, RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute(LoginInterceptor.SESSION_USER);
        if (user == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "标记“期待”需要先登录。");
            return "redirect:/login?redirect=/activities/" + id;
        }
        try {
            boolean wished = interactionService.toggleWish(id, user);
            redirectAttributes.addFlashAttribute("successMessage",
                    wished ? "已标记期待，活动有进展会第一时间通知你。" : "已取消期待。");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/activities/" + id;
    }

    /** 讨论区留言：管理员 / 学校审批员 / 活动负责人回复会带官方标识。 */
    @PostMapping("/activities/{id}/comments")
    public String comment(@PathVariable Long id,
                          @RequestParam String content,
                          HttpSession session,
                          RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute(LoginInterceptor.SESSION_USER);
        if (user == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "留言需要先登录。");
            return "redirect:/login?redirect=/activities/" + id;
        }
        try {
            ActivityComment saved = interactionService.addComment(id, user, content);
            redirectAttributes.addFlashAttribute("successMessage",
                    saved.isStaff() ? "已作为官方身份回复。" : "留言已发布。");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/activities/" + id + "#discussion";
    }

    /** 浏览计数：详情页停留 5 秒后由前端调用，返回最新浏览次数。 */
    @PostMapping("/api/activities/{id}/view")
    @ResponseBody
    public Map<String, Object> view(@PathVariable Long id) {
        activityService.addView(id);
        return Map.of("ok", true, "views", activityService.findById(id).map(Activity::getViewCount).orElse(0));
    }
}
