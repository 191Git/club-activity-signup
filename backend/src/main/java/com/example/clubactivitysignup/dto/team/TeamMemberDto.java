package com.example.clubactivitysignup.dto.team;

/**
 * 队伍成员（脱敏）：peerRef 仅用于私信跳转，不展示数字，不含手机号 / 学号。
 */
public record TeamMemberDto(Long peerRef, String nickname, boolean captain, boolean self) {
}
