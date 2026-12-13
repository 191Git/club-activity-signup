package com.example.clubactivitysignup.dto.evaluation;

import java.time.LocalDateTime;

/**
 * 活动评价出参：不含 userId / username / realName / phone / studentId。
 */
public record EvaluationResponse(
        Long id,
        Long activityId,
        String nickname,
        Integer rating,
        String content,
        boolean isAnonymous,
        LocalDateTime createdAt) {
}
