package com.example.clubactivitysignup.controller.api;

import com.example.clubactivitysignup.common.ApiResponse;
import com.example.clubactivitysignup.dto.stats.StatsOverviewDto;
import com.example.clubactivitysignup.service.StatsService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 数据看板 REST 接口（P6）：仅平台管理人员（社团管理员 / 学校审批员）可访问。
 * <p>只做 DTO 转换，统计口径全部复用 StatsService.overview()。</p>
 */
@RestController
@RequestMapping("/api/stats")
@PreAuthorize("hasAnyRole('ADMIN', 'SCHOOL', 'SUPER_ADMIN')")
public class StatsApiController {

    private final StatsService statsService;

    public StatsApiController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping("/overview")
    public ApiResponse<StatsOverviewDto> overview() {
        return ApiResponse.ok(StatsOverviewDto.from(statsService.overview()));
    }
}
