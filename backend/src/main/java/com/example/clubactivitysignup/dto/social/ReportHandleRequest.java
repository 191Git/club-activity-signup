package com.example.clubactivitysignup.dto.social;

/**
 * 举报处理入参：action = DISMISS / DELETE_TARGET。
 */
public record ReportHandleRequest(String action, String handleRemark) {
}
