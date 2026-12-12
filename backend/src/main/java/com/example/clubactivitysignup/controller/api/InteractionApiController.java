package com.example.clubactivitysignup.controller.api;

import com.example.clubactivitysignup.common.ApiResponse;
import com.example.clubactivitysignup.entity.Activity;
import com.example.clubactivitysignup.service.ActivityService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 互动 REST 接口：浏览次数上报（原有页面路由 /activities/{id}/wish 等保持不变）。
 */
@RestController
public class InteractionApiController {

    private final ActivityService activityService;

    public InteractionApiController(ActivityService activityService) {
        this.activityService = activityService;
    }

    /** 浏览计数：详情页停留 5 秒后由前端调用，返回最新浏览次数。 */
    @PostMapping("/api/activities/{id}/view")
    public ApiResponse<Map<String, Object>> view(@PathVariable Long id) {
        activityService.addView(id);
        int views = activityService.findById(id).map(Activity::getViewCount).orElse(0);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("activityId", id);
        data.put("views", views);
        return ApiResponse.ok(data);
    }
}
