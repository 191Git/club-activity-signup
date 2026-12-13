package com.example.clubactivitysignup.dto.social;

/**
 * 黑名单项：peerRef 仅用于解除拉黑。
 */
public record BlockedUserDto(Long peerRef, String nickname) {
}
