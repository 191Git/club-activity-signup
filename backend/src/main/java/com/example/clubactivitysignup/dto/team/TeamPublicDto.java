package com.example.clubactivitysignup.dto.team;

import com.example.clubactivitysignup.entity.TeamRecruit;

/**
 * 活动详情页的公开组队信息：不含用户 id、手机号等联系方式。
 */
public record TeamPublicDto(
        Long id,
        String title,
        String description,
        Integer neededCount,
        int memberCount,
        int remaining,
        String status,
        String statusLabel,
        String createdAtText) {

    public static TeamPublicDto from(TeamRecruit recruit) {
        return new TeamPublicDto(
                recruit.getId(),
                recruit.getTitle(),
                recruit.getDescription(),
                recruit.getNeededCount(),
                recruit.getMemberCount(),
                recruit.getRemaining(),
                recruit.getStatus().name(),
                recruit.getStatus().getLabel(),
                recruit.getCreatedAtText());
    }
}
