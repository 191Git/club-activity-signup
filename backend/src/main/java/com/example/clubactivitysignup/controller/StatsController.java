package com.example.clubactivitysignup.controller;

import com.example.clubactivitysignup.common.Permissions;
import com.example.clubactivitysignup.config.LoginInterceptor;
import com.example.clubactivitysignup.entity.User;
import com.example.clubactivitysignup.service.StatsService;
import jakarta.servlet.http.HttpSession;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * 数据看板控制器：仅平台管理人员（社团管理员 / 学校审批员）可访问。
 */
@Controller
@Profile("!spa")
public class StatsController {

    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping("/stats")
    public String stats(Model model, HttpSession session, RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute(LoginInterceptor.SESSION_USER);
        if (!Permissions.canViewStats(user)) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "数据看板仅对平台管理人员开放。当前角色：" + (user == null ? "未登录" : user.getRole().getLabel()));
            return "redirect:/activities";
        }
        model.addAttribute("stats", statsService.overview());
        return "stats";
    }
}
