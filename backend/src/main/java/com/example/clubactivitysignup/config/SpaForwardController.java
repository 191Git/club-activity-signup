package com.example.clubactivitysignup.config;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * SPA 静态托管（profile=spa 时启用）：把前端路由转发给 index.html，避免刷新 404。
 * <p>不转发 /api/**，保证 REST 接口仍由 controller.api 处理。</p>
 */
@Controller
@Profile("spa")
public class SpaForwardController {

    @GetMapping({
            "/",
            "/login",
            "/register",
            "/activities",
            "/activities/**",
            "/admin/activities",
            "/approvals",
            "/stats",
            "/my-registrations",
            "/teams",
            "/teams/**",
            "/search",
            "/reports",
            "/messages",
            "/manage/**"
    })
    public String forwardToIndex() {
        return "forward:/index.html";
    }
}
