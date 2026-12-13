package com.example.clubactivitysignup.dto.social;

import com.example.clubactivitysignup.entity.CelebrationType;
import jakarta.validation.constraints.NotNull;

/**
 * 期待/撒花点击入参。
 */
public record CelebrationRequest(@NotNull(message = "请选择互动类型") CelebrationType type) {
}
