package com.example.clubactivitysignup.dto.team;

import java.util.List;

/**
 * 队伍详情（公开只读）：不含用户 id / 手机号 / 学号。
 */
public record TeamDetailDto(
        Long id,
        Long activityId,
        String activityTitle,
        String title,
        String description,
        Integer neededCount,
        int memberCount,
        int remaining,
        String status,
        String statusLabel,
        String createdAtText,
        List<TeamMemberDto> members,
        String contact,
        boolean mine,
        boolean joined) {
}
