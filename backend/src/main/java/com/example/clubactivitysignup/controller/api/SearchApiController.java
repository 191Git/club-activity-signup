package com.example.clubactivitysignup.controller.api;

import com.example.clubactivitysignup.common.ApiResponse;
import com.example.clubactivitysignup.dto.activity.ActivitySummaryDto;
import com.example.clubactivitysignup.dto.activity.PageDto;
import com.example.clubactivitysignup.entity.Activity;
import com.example.clubactivitysignup.entity.ActivityCategory;
import com.example.clubactivitysignup.service.ActivityService;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 搜索 REST 接口：与活动列表同构，仅检索已发布活动。
 */
@RestController
public class SearchApiController {

    private static final int MAX_PAGE_SIZE = 50;

    private final ActivityService activityService;

    public SearchApiController(ActivityService activityService) {
        this.activityService = activityService;
    }

    @GetMapping("/api/search")
    public ApiResponse<PageDto<ActivitySummaryDto>> search(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) ActivityCategory category,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Page<Activity> result = activityService.searchPublished(keyword, category, null, safePage, safeSize);
        return ApiResponse.ok("共检索到 " + result.getTotalElements() + " 条活动",
                PageDto.of(result, ActivitySummaryDto::from));
    }
}
