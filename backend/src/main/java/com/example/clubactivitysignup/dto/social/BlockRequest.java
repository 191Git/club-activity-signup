package com.example.clubactivitysignup.dto.social;

import jakarta.validation.constraints.NotNull;

/**
 * 拉黑入参。
 */
public record BlockRequest(@NotNull(message = "请选择要拉黑的用户") Long userId) {
}
