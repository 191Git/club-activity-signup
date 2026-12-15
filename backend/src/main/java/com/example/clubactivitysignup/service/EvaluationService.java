package com.example.clubactivitysignup.service;

import com.example.clubactivitysignup.common.AnonymousNames;
import com.example.clubactivitysignup.common.BizException;
import com.example.clubactivitysignup.config.SensitiveWordFilter;
import com.example.clubactivitysignup.dto.activity.PageDto;
import com.example.clubactivitysignup.dto.evaluation.EvaluationResponse;
import com.example.clubactivitysignup.dto.evaluation.EvaluationUpsertRequest;
import com.example.clubactivitysignup.entity.Activity;
import com.example.clubactivitysignup.entity.ActivityEvaluation;
import com.example.clubactivitysignup.entity.ActivityStatus;
import com.example.clubactivitysignup.repository.ActivityEvaluationRepository;
import com.example.clubactivitysignup.repository.ActivityRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 活动评价业务：一个用户一个活动只能一条；内容过敏感词；不返回任何用户身份字段。
 */
@Service
public class EvaluationService {

    private final ActivityEvaluationRepository evaluationRepository;
    private final ActivityRepository activityRepository;
    private final SensitiveWordFilter sensitiveWordFilter;
    private final AuditLogService auditLogService;

    public EvaluationService(ActivityEvaluationRepository evaluationRepository, ActivityRepository activityRepository,
                             SensitiveWordFilter sensitiveWordFilter, AuditLogService auditLogService) {
        this.evaluationRepository = evaluationRepository;
        this.activityRepository = activityRepository;
        this.sensitiveWordFilter = sensitiveWordFilter;
        this.auditLogService = auditLogService;
    }

    public PageDto<EvaluationResponse> list(Long activityId, int page, int size) {
        Page<ActivityEvaluation> result = evaluationRepository
                .findByActivityIdAndDeletedFalseOrderByCreatedAtDesc(
                        activityId, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50)));
        return PageDto.of(result, this::toResponse);
    }

    @Transactional
    public EvaluationResponse create(Long activityId, Long userId, String actorName, EvaluationUpsertRequest request) {
        Activity activity = activityRepository.findById(activityId)
                .orElseThrow(() -> new BizException(404, "活动不存在或已被删除"));
        if (activity.getStatus() != ActivityStatus.FINISHED) {
            throw new BizException(400, "活动未结束，暂不能评价");
        }
        sensitiveWordFilter.assertClean(request.content());
        if (evaluationRepository.existsByActivityIdAndUserId(activityId, userId)) {
            throw new BizException(400, "您已评价过该活动");
        }

        ActivityEvaluation evaluation = new ActivityEvaluation();
        evaluation.setActivityId(activityId);
        evaluation.setUserId(userId);
        evaluation.setRating(request.rating());
        evaluation.setContent(request.content().trim());
        evaluation.setAnonymous(Boolean.TRUE.equals(request.isAnonymous()));
        evaluation.setCreatedAt(java.time.LocalDateTime.now());
        evaluation.setUpdatedAt(java.time.LocalDateTime.now());
        ActivityEvaluation saved = evaluationRepository.save(evaluation);

        auditLogService.record(userId, actorName, "HANDLE_EVALUATION", "ACTIVITY", activityId,
                "评分 " + request.rating() + " 星");
        return toResponse(saved);
    }

    private EvaluationResponse toResponse(ActivityEvaluation evaluation) {
        String nickname = evaluation.isAnonymous()
                ? "匿名同学"
                : AnonymousNames.of(evaluation.getUserId());
        return new EvaluationResponse(
                evaluation.getId(),
                evaluation.getActivityId(),
                nickname,
                evaluation.getRating(),
                evaluation.getContent(),
                evaluation.isAnonymous(),
                evaluation.getCreatedAt());
    }
}
