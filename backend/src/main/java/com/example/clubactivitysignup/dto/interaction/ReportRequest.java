package com.example.clubactivitysignup.dto.interaction;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 举报入参：目标类型固定 COMMENT，原因必填。
 */
public record ReportRequest(
        @NotBlank(message = "请填写举报原因")
        @Size(max = 200, message = "举报原因不能超过 200 个字符")
        String reason) {
}
