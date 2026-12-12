package com.example.clubactivitysignup.dto.approval;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 学校驳回入参：驳回原因必填，空值由 Bean Validation 直接返回 400（P5）。
 */
public record RejectRequest(
        @NotBlank(message = "驳回必须填写原因")
        @Size(max = 255, message = "驳回原因不能超过 255 个字符")
        String remark
) {
}
