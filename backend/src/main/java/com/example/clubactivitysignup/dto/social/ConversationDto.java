package com.example.clubactivitysignup.dto.social;

/**
 * 会话列表项：peerRef 为内部引用，仅用于打开聊天，不展示给用户。
 */
public record ConversationDto(
        Long peerRef,
        String nickname,
        String lastContent,
        String createdAtText,
        long unreadCount,
        boolean system) {
}
