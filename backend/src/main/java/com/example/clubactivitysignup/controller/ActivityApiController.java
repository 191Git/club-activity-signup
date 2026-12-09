package com.example.clubactivitysignup.controller;

import com.example.clubactivitysignup.common.Result;
import com.example.clubactivitysignup.entity.Activity;
import com.example.clubactivitysignup.service.ActivityService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 活动 JSON 接口：只暴露已发布的活动，写操作需管理员（这里仅提供只读查询，写操作走页面控制器）。
 */
@RestController
@RequestMapping("/api/activities")
public class ActivityApiController {

    private final ActivityService activityService;

    public ActivityApiController(ActivityService activityService) {
        this.activityService = activityService;
    }

    /** 已发布活动列表（支持关键词筛选）。 */
    @GetMapping
    public Result<List<Activity>> list(@RequestParam(required = false) String keyword) {
        List<Activity> list = activityService.searchPublished(keyword, null, null, 0, 100).getContent();
        return Result.success("共 " + list.size() + " 条已发布活动", list);
    }

    /** 单个已发布活动详情。 */
    @GetMapping("/{id}")
    public Result<Activity> detail(@PathVariable Long id) {
        return activityService.findById(id)
                .filter(Activity::isPublished)
                .map(Result::success)
                .orElseGet(() -> Result.error(404, "活动不存在或尚未发布"));
    }
}
