package com.example.clubactivitysignup.controller.api;

import com.example.clubactivitysignup.common.ApiResponse;
import com.example.clubactivitysignup.dto.stats.PublicStatsDto;
import com.example.clubactivitysignup.service.StatsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 门户首页公开统计接口（只读）：仅暴露 4 个计数，供游客首页展示。
 * <p>数据直接复用 StatsService.overview() 的计算结果，不新增查询。
 * 管理端 /api/stats/overview 的 ADMIN/SCHOOL 权限保持不变。</p>
 */
@RestController
@RequestMapping("/api/stats")
public class StatsPublicApiController {

    private final StatsService statsService;

    public StatsPublicApiController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping("/public")
    public ApiResponse<PublicStatsDto> publicStats() {
        return ApiResponse.ok(PublicStatsDto.from(statsService.overview()));
    }
}
