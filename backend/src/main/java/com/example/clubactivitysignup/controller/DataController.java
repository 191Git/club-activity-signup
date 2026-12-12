package com.example.clubactivitysignup.controller;

import com.example.clubactivitysignup.common.Result;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * 数据接口控制器：健康检查公开。
 * <p>统计总览已迁移到 controller.api.StatsApiController（/api/stats/overview）。</p>
 */
@Controller
public class DataController {

    /** 健康检查，方便课前确认服务已启动。 */
    @GetMapping("/api/ping")
    @ResponseBody
    public Result<String> ping() {
        return Result.success("pong", "社团活动报名平台运行正常");
    }
}
