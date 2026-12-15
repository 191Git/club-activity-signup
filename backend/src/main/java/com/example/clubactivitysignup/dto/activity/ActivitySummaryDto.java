package com.example.clubactivitysignup.dto.activity;

import com.example.clubactivitysignup.entity.Activity;

import java.time.LocalDateTime;

/**
 * 活动列表项（脱敏，不含 applicant 实体与任何用户密码字段）。
 */
public record ActivitySummaryDto(
        Long id,
        String title,
        String category,
        String categoryLabel,
        String organizer,
        String location,
        LocalDateTime startTime,
        LocalDateTime endTime,
        Integer capacity,
        int registeredCount,
        int remainingSeats,
        String status,
        String statusLabel,
        boolean allowTeam,
        int viewCount,
        int wishCount,
        String heatLevel,
        String descriptionExcerpt,
        String coverUrl) {

    public static ActivitySummaryDto from(Activity activity) {
        return new ActivitySummaryDto(
                activity.getId(),
                activity.getTitle(),
                activity.getCategory() == null ? null : activity.getCategory().name(),
                activity.getCategory() == null ? null : activity.getCategory().getLabel(),
                activity.getOrganizer(),
                activity.getLocation(),
                activity.getStartTime(),
                activity.getEndTime(),
                activity.getCapacity(),
                activity.getRegisteredCount(),
                activity.getRemainingSeats(),
                activity.getStatus() == null ? null : activity.getStatus().name(),
                activity.getStatus() == null ? null : activity.getStatus().getLabel(),
                activity.isAllowTeam(),
                activity.getViewCount(),
                activity.getWishCount(),
                activity.getHeatLevel(),
                activity.getDescriptionExcerpt(),
                activity.getCoverUrl());
    }
}
