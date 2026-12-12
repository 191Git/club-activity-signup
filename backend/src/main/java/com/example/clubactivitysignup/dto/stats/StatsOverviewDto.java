package com.example.clubactivitysignup.dto.stats;

import com.example.clubactivitysignup.dto.CategoryStat;
import com.example.clubactivitysignup.dto.StatsOverview;
import com.example.clubactivitysignup.dto.TopActivity;
import com.example.clubactivitysignup.entity.Registration;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 数据看板出参（脱敏）：不序列化 Registration / User 实体，避免把密码等字段带到前端。
 */
public record StatsOverviewDto(
        long activityCount,
        long openActivityCount,
        long registrationCount,
        long userCount,
        long pendingApprovalCount,
        long openTeamCount,
        long averageRegistrations,
        List<CategoryItem> categoryStats,
        List<TopItem> topActivities,
        List<RecentItem> recentRegistrations) {

    public record CategoryItem(String label, long count, int percent) {
    }

    public record TopItem(Long activityId, String title, String organizer, String categoryLabel,
                          long registrations, int capacity, int percent) {
    }

    public record RecentItem(Long id, String activityTitle, String username, String remark, String createdAtText) {
    }

    public static StatsOverviewDto from(StatsOverview overview) {
        List<CategoryItem> categories = overview.getCategoryStats().stream()
                .map((CategoryStat item) -> new CategoryItem(item.getLabel(), item.getCount(), item.getPercent()))
                .toList();

        List<TopItem> top = overview.getTopActivities().stream()
                .map((TopActivity item) -> new TopItem(item.getActivityId(), item.getTitle(), item.getOrganizer(),
                        item.getCategoryLabel(), item.getRegistrations(), item.getCapacity(), item.getPercent()))
                .toList();

        List<RecentItem> recent = overview.getRecentRegistrations().stream()
                .map(StatsOverviewDto::toRecentItem)
                .toList();

        return new StatsOverviewDto(
                overview.getActivityCount(),
                overview.getOpenActivityCount(),
                overview.getRegistrationCount(),
                overview.getUserCount(),
                overview.getPendingApprovalCount(),
                overview.getOpenTeamCount(),
                overview.getAverageRegistrations(),
                categories,
                top,
                recent);
    }

    private static RecentItem toRecentItem(Registration registration) {
        String activityTitle = registration.getActivity() == null ? null : registration.getActivity().getTitle();
        String username = null;
        if (registration.getUser() != null) {
            String realName = registration.getUser().getRealName();
            username = StringUtils.hasText(realName) ? realName : registration.getUser().getUsername();
        }
        return new RecentItem(registration.getId(), activityTitle, username,
                registration.getRemark(), registration.getCreatedAtText());
    }
}
