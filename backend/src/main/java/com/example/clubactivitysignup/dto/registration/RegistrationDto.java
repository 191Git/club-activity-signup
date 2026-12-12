package com.example.clubactivitysignup.dto.registration;

import com.example.clubactivitysignup.entity.Registration;

import java.time.LocalDateTime;

/**
 * 报名记录出参（脱敏，不含 user 实体）。
 */
public record RegistrationDto(
        Long id,
        Long activityId,
        String activityTitle,
        LocalDateTime activityStartTime,
        String activityStatus,
        String activityStatusLabel,
        String remark,
        LocalDateTime createdAt) {

    public static RegistrationDto from(Registration registration) {
        var activity = registration.getActivity();
        return new RegistrationDto(
                registration.getId(),
                activity == null ? null : activity.getId(),
                activity == null ? null : activity.getTitle(),
                activity == null ? null : activity.getStartTime(),
                activity == null || activity.getStatus() == null ? null : activity.getStatus().name(),
                activity == null || activity.getStatus() == null ? null : activity.getStatus().getLabel(),
                registration.getRemark(),
                registration.getCreatedAt());
    }
}
