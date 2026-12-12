package com.example.clubactivitysignup.dto.registration;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * REST 报名请求体。
 */
public record RegistrationCreateRequest(
        @NotNull(message = "activityId 不能为空") Long activityId,
        @Size(max = 255, message = "备注不能超过 255 个字符") String remark) {
}
