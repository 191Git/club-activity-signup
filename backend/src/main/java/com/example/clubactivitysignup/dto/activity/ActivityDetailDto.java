package com.example.clubactivitysignup.dto.activity;

import com.example.clubactivitysignup.entity.Activity;

import java.time.LocalDateTime;

/**
 * 活动详情（脱敏）：只暴露提交人姓名，绝不返回 User 实体或密码。
 */
public record ActivityDetailDto(
        Long id,
        String title,
        String category,
        String categoryLabel,
        String organizer,
        String college,
        String leaders,
        String location,
        LocalDateTime startTime,
        LocalDateTime endTime,
        Integer capacity,
        int registeredCount,
        int remainingSeats,
        String status,
        String statusLabel,
        String approvalStatus,
        String approvalStatusLabel,
        String description,
        String applicantName,
        boolean allowTeam,
        int viewCount,
        int wishCount,
        String heatLevel,
        LocalDateTime createdAt,
        String coverUrl,
        String stampUrl,
        String approvalRemark) {

    public static ActivityDetailDto from(Activity activity) {
        return new ActivityDetailDto(
                activity.getId(),
                activity.getTitle(),
                activity.getCategory() == null ? null : activity.getCategory().name(),
                activity.getCategory() == null ? null : activity.getCategory().getLabel(),
                activity.getOrganizer(),
                activity.getCollege(),
                activity.getLeaders(),
                activity.getLocation(),
                activity.getStartTime(),
                activity.getEndTime(),
                activity.getCapacity(),
                activity.getRegisteredCount(),
                activity.getRemainingSeats(),
                activity.getStatus() == null ? null : activity.getStatus().name(),
                activity.getStatus() == null ? null : activity.getStatus().getLabel(),
                activity.getApprovalStatus() == null ? null : activity.getApprovalStatus().name(),
                activity.getApprovalStatus() == null ? null : activity.getApprovalStatus().getLabel(),
                activity.getDescription(),
                activity.getApplicantName(),
                activity.isAllowTeam(),
                activity.getViewCount(),
                activity.getWishCount(),
                activity.getHeatLevel(),
                activity.getCreatedAt(),
                activity.getCoverUrl(),
                activity.getStampUrl(),
                activity.getApprovalRemark());
    }
}
