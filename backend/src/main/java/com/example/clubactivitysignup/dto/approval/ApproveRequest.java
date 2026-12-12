package com.example.clubactivitysignup.dto.approval;

import jakarta.validation.constraints.Size;

/**
 * 学校审批通过入参：审批意见选填（P5）。
 */
public record ApproveRequest(
        @Size(max = 255, message = "审批意见不能超过 255 个字符")
        String remark
) {
}
