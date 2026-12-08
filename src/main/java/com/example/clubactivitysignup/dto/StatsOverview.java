package com.example.clubactivitysignup.dto;

import com.example.clubactivitysignup.entity.Registration;

import java.util.List;

/**
 * 数据看板汇总结果（仅统计已发布活动）。
 */
public class StatsOverview {

    private final long activityCount;
    private final long openActivityCount;
    private final long registrationCount;
    private final long userCount;
    private final long pendingApprovalCount;
    private final long openTeamCount;
    private final List<CategoryStat> categoryStats;
    private final List<TopActivity> topActivities;
    private final List<Registration> recentRegistrations;

    public StatsOverview(long activityCount, long openActivityCount, long registrationCount, long userCount,
                         long pendingApprovalCount, long openTeamCount,
                         List<CategoryStat> categoryStats, List<TopActivity> topActivities,
                         List<Registration> recentRegistrations) {
        this.activityCount = activityCount;
        this.openActivityCount = openActivityCount;
        this.registrationCount = registrationCount;
        this.userCount = userCount;
        this.pendingApprovalCount = pendingApprovalCount;
        this.openTeamCount = openTeamCount;
        this.categoryStats = categoryStats;
        this.topActivities = topActivities;
        this.recentRegistrations = recentRegistrations;
    }

    public long getActivityCount() {
        return activityCount;
    }

    public long getOpenActivityCount() {
        return openActivityCount;
    }

    public long getRegistrationCount() {
        return registrationCount;
    }

    public long getUserCount() {
        return userCount;
    }

    public long getPendingApprovalCount() {
        return pendingApprovalCount;
    }

    public long getOpenTeamCount() {
        return openTeamCount;
    }

    public List<CategoryStat> getCategoryStats() {
        return categoryStats;
    }

    public List<TopActivity> getTopActivities() {
        return topActivities;
    }

    public List<Registration> getRecentRegistrations() {
        return recentRegistrations;
    }

    /** 平均每场活动报名人数。 */
    public long getAverageRegistrations() {
        if (activityCount == 0) {
            return 0;
        }
        return Math.round((double) registrationCount / activityCount);
    }
}
