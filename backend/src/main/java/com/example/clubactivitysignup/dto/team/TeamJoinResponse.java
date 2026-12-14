package com.example.clubactivitysignup.dto.team;

/**
 * 加入队伍结果：是否顺带创建了活动报名 + 最新报名数。
 */
public record TeamJoinResponse(
        String message,
        TeamDetailDto team,
        boolean newlyRegistered,
        long registrationCount) {
}
