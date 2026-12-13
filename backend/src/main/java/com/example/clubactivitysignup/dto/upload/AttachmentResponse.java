package com.example.clubactivitysignup.dto.upload;

import java.time.LocalDateTime;

/**
 * 附件出参：不含 uploaderId 等身份字段。
 */
public record AttachmentResponse(
        Long id,
        String fileName,
        String url,
        Long fileSize,
        String contentType,
        LocalDateTime uploadedAt) {
}
