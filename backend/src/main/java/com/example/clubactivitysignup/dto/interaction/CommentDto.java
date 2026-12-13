package com.example.clubactivitysignup.dto.interaction;

import com.example.clubactivitysignup.common.AnonymousNames;
import com.example.clubactivitysignup.entity.ActivityComment;

import java.time.format.DateTimeFormatter;

/**
 * 讨论区留言出参：只有匿名昵称与内容，不含 userId / username / realName。
 */
public record CommentDto(
        Long id,
        String nickname,
        String content,
        String createdAtText,
        String staffLabel,
        boolean mine) {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("MM-dd HH:mm");

    public static CommentDto from(ActivityComment comment, Long currentUserId) {
        Long authorId = comment.getUser() == null ? null : comment.getUser().getId();
        String staffLabel = null;
        if (comment.isStaff()) {
            staffLabel = comment.getUser() != null && comment.getUser().getRole() == com.example.clubactivitysignup.entity.UserRole.SCHOOL
                    ? "学校审批员" : "平台";
        }
        return new CommentDto(
                comment.getId(),
                AnonymousNames.of(authorId),
                comment.getContent(),
                comment.getCreatedAt() == null ? "" : comment.getCreatedAt().format(TIME),
                staffLabel,
                currentUserId != null && currentUserId.equals(authorId));
    }
}
