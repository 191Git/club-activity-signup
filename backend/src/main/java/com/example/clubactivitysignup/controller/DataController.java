package com.example.clubactivitysignup.controller;

import com.example.clubactivitysignup.common.Permissions;
import com.example.clubactivitysignup.common.Result;
import com.example.clubactivitysignup.config.LoginInterceptor;
import com.example.clubactivitysignup.dto.StatsOverview;
import com.example.clubactivitysignup.entity.User;
import com.example.clubactivitysignup.service.StatsService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * 数据接口控制器：统计接口仅管理人员可用，健康检查公开。
 */
@Controller
public class DataController {

    private final StatsService statsService;

    public DataController(StatsService statsService) {
        this.statsService = statsService;
    }

    /** 统计总览 JSON（仅管理人员）。 */
    @GetMapping("/api/stats/overview")
    @ResponseBody
    public Result<StatsOverview> overview(HttpSession session) {
        User user = (User) session.getAttribute(LoginInterceptor.SESSION_USER);
        if (!Permissions.canViewStats(user)) {
            return Result.error(403, "数据看板仅对平台管理人员开放");
        }
        return Result.success(statsService.overview());
    }

    /** 健康检查，方便课前确认服务已启动。 */
    @GetMapping("/api/ping")
    @ResponseBody
    public Result<String> ping() {
        return Result.success("pong", "社团活动报名平台运行正常");
    }
}
