package com.example.clubactivitysignup.dto.stats;

import com.example.clubactivitysignup.dto.StatsOverview;

/**
 * 门户首页公开统计（只读）：仅 4 个计数，不含任何用户/报名明细或敏感字段。
 */
public record PublicStatsDto(
        long activityCount,
        long openActivityCount,
        long registrationCount,
        long teamCount) {

    public static PublicStatsDto from(StatsOverview overview) {
        return new PublicStatsDto(
                overview.getActivityCount(),
                overview.getOpenActivityCount(),
                overview.getRegistrationCount(),
                overview.getOpenTeamCount());
    }
}
