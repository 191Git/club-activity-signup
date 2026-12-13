package com.example.clubactivitysignup.dto.social;

/**
 * 举报列表项（管理端）：举报人只显示匿名昵称。
 */
public record ReportItemDto(
        Long id,
        String targetType,
        Long targetId,
        String reason,
        String status,
        String reporterNickname,
        String targetSummary,
        String createdAtText) {
}
