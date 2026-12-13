package com.example.clubactivitysignup.controller.api;

import com.example.clubactivitysignup.common.ApiResponse;
import com.example.clubactivitysignup.common.BizException;
import com.example.clubactivitysignup.dto.activity.ActivityDetailDto;
import com.example.clubactivitysignup.dto.activity.ActivitySummaryDto;
import com.example.clubactivitysignup.dto.activity.PageDto;
import com.example.clubactivitysignup.entity.Activity;
import com.example.clubactivitysignup.entity.ActivityCategory;
import com.example.clubactivitysignup.entity.ActivityStatus;
import com.example.clubactivitysignup.dto.team.TeamPublicDto;
import com.example.clubactivitysignup.service.TeamService;
import com.example.clubactivitysignup.service.ActivityService;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 活动 REST 接口：只读、只返回已发布活动，统一 ApiResponse（成功 code=0）。
 */
@RestController
@RequestMapping("/api/activities")
public class ActivityApiController {

    private static final int MAX_PAGE_SIZE = 50;

    private final ActivityService activityService;
    private final TeamService teamService;

    public ActivityApiController(ActivityService activityService, TeamService teamService) {
        this.activityService = activityService;
        this.teamService = teamService;
    }

    /** 已发布活动分页列表：keyword / category / page / size。 */
    @GetMapping
    public ApiResponse<PageDto<ActivitySummaryDto>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) ActivityCategory category,
            @RequestParam(required = false) ActivityStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Page<Activity> result = activityService.searchPublished(keyword, category, status, safePage, safeSize);
        return ApiResponse.ok(PageDto.of(result, ActivitySummaryDto::from));
    }

    /** 已发布活动详情（不含 applicant 实体，只给姓名）。 */
    @GetMapping("/{id}")
    public ApiResponse<ActivityDetailDto> detail(@PathVariable Long id) {
        Activity activity = activityService.findById(id)
                .orElseThrow(() -> new BizException(404, "活动不存在或已被删除"));
        if (!activity.isPublished()) {
            throw new BizException(404, "活动尚未发布，暂时无法查看");
        }
        return ApiResponse.ok(ActivityDetailDto.from(activity));
    }

    /** 活动详情页的组队招募（公开只读，DTO 不含用户 id / 手机号）。 */
    @GetMapping("/{id}/teams")
    public ApiResponse<List<TeamPublicDto>> teams(@PathVariable Long id) {
        Activity activity = activityService.findById(id)
                .orElseThrow(() -> new BizException(404, "活动不存在或已被删除"));
        if (!activity.isPublished()) {
            throw new BizException(404, "活动尚未发布，暂时无法查看");
        }
        return ApiResponse.ok(teamService.findByActivity(id).stream().map(TeamPublicDto::from).toList());
    }
}
