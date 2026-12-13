package com.example.clubactivitysignup.dto.social;

import com.example.clubactivitysignup.common.AnonymousNames;
import com.example.clubactivitysignup.entity.PrivateMessage;

import java.time.format.DateTimeFormatter;

/**
 * 私信出参：不含双方 userId。
 */
public record MessageDto(
        Long id,
        boolean mine,
        String nickname,
        String content,
        String createdAtText,
        String activityTitle) {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("MM-dd HH:mm");

    public static MessageDto from(PrivateMessage message, Long currentUserId) {
        Long fromId = message.getFromUser().getId();
        Long toId = message.getToUser().getId();
        Long peerId = currentUserId != null && currentUserId.equals(fromId) ? toId : fromId;
        return new MessageDto(
                message.getId(),
                currentUserId != null && currentUserId.equals(fromId),
                AnonymousNames.of(peerId),
                message.getContent(),
                message.getCreatedAt() == null ? "" : message.getCreatedAt().format(TIME),
                message.getActivity() == null ? null : message.getActivity().getTitle());
    }
}
