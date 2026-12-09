package com.example.clubactivitysignup.controller;

import com.example.clubactivitysignup.common.Result;
import com.example.clubactivitysignup.entity.Activity;
import com.example.clubactivitysignup.entity.ActivityCategory;
import com.example.clubactivitysignup.entity.ActivityStatus;
import com.example.clubactivitysignup.service.ActivityService;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.List;

/**
 * 搜索控制器：顶部搜索框的快速检索入口，同时提供 JSON 检索接口（仅检索已发布活动）。
 */
@Controller
public class SearchController {

    private static final int PAGE_SIZE = 6;

    private final ActivityService activityService;

    public SearchController(ActivityService activityService) {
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

    /** 快速检索页面：按关键词搜索活动名称 / 主办方 / 地点。 */
    @GetMapping("/search")
    public String searchPage(@RequestParam(required = false) String keyword,
                             @RequestParam(defaultValue = "0") int page,
                             Model model) {
        Page<Activity> result = activityService.searchPublished(keyword, null, null, page, PAGE_SIZE);
        model.addAttribute("page", result);
        model.addAttribute("activities", result.getContent());
        model.addAttribute("keyword", keyword);
        model.addAttribute("category", null);
        model.addAttribute("status", null);
        return "activity-list";
    }

    /** 快速检索 JSON 接口。 */
    @GetMapping("/api/search")
    @ResponseBody
    public Result<List<Activity>> searchApi(@RequestParam(required = false) String keyword) {
        List<Activity> list = activityService.searchPublished(keyword, null, null, 0, 50).getContent();
        return Result.success("共检索到 " + list.size() + " 条活动", list);
    }
}
