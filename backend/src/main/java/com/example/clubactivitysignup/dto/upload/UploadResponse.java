package com.example.clubactivitysignup.dto.upload;

/**
 * 上传结果：storedName 仅调试用，页面不展示。
 */
public record UploadResponse(String url, String storedName, Long fileSize) {
}
