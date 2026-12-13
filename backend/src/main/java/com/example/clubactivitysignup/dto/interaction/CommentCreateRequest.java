package com.example.clubactivitysignup.dto.interaction;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 发表评论/留言入参。
 */
public record CommentCreateRequest(
        @NotBlank(message = "留言内容不能为空")
        @Size(max = 500, message = "留言不能超过 500 个字符")
        String content) {
}
