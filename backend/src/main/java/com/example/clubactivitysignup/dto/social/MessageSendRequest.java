package com.example.clubactivitysignup.dto.social;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 发送私信入参。
 */
public record MessageSendRequest(
        @NotNull(message = "请选择收件人") Long toUserId,
        Long activityId,
        @NotBlank(message = "私信内容不能为空")
        @Size(max = 500, message = "私信不能超过 500 个字符")
        String content) {
}
