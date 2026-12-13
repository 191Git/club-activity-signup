package com.example.clubactivitysignup.controller.api;

import com.example.clubactivitysignup.common.ApiResponse;
import com.example.clubactivitysignup.dto.activity.ActivityDetailDto;
import com.example.clubactivitysignup.dto.approval.ApproveRequest;
import com.example.clubactivitysignup.dto.approval.RejectRequest;
import com.example.clubactivitysignup.entity.Activity;
import com.example.clubactivitysignup.entity.User;
import com.example.clubactivitysignup.repository.UserRepository;
import com.example.clubactivitysignup.security.UserPrincipal;
import com.example.clubactivitysignup.service.ActivityService;
import com.example.clubactivitysignup.service.AuditLogService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 学校审批 REST 接口（P5）：待审批 / 已处理列表，通过 / 驳回。
 * <p>成功审批写入 audit_logs，detail 只放审批意见，不含敏感信息。</p>
 */
@RestController
@RequestMapping("/api/approvals")
@PreAuthorize("hasAnyRole('SCHOOL', 'SUPER_ADMIN')")
public class ApprovalApiController {

    private final ActivityService activityService;
    private final AuditLogService auditLogService;
    private final UserRepository userRepository;

    public ApprovalApiController(ActivityService activityService, AuditLogService auditLogService,
                                 UserRepository userRepository) {
        this.activityService = activityService;
        this.auditLogService = auditLogService;
        this.userRepository = userRepository;
    }

    /** 待审批列表（PENDING）。 */
    @GetMapping("/pending")
    public ApiResponse<List<ActivityDetailDto>> pending() {
        return ApiResponse.ok(activityService.findPending().stream()
                .map(ActivityDetailDto::from).toList());
    }

    /** 已处理列表（APPROVED / PUBLISHED / REJECTED）。 */
    @GetMapping("/processed")
    public ApiResponse<List<ActivityDetailDto>> processed() {
        return ApiResponse.ok(activityService.findProcessed().stream()
                .map(ActivityDetailDto::from).toList());
    }

    /** 审批通过：意见选填，没带请求体也能通过。 */
    @PostMapping("/{id}/approve")
    public ApiResponse<ActivityDetailDto> approve(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) ApproveRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        String remark = request == null ? null : request.remark();
        Activity activity = activityService.approve(id, remark);
        audit(principal, "APPROVE_ACTIVITY", activity, remark);
        return ApiResponse.ok("审批通过", ActivityDetailDto.from(activity));
    }

    /** 驳回：原因必填，空字符串由 Bean Validation 返回 400。 */
    @PostMapping("/{id}/reject")
    public ApiResponse<ActivityDetailDto> reject(
            @PathVariable Long id,
            @Valid @RequestBody RejectRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        Activity activity = activityService.reject(id, request.remark());
        audit(principal, "REJECT_ACTIVITY", activity, request.remark());
        return ApiResponse.ok("已驳回", ActivityDetailDto.from(activity));
    }

    private void audit(UserPrincipal principal, String action, Activity activity, String detail) {
        User actor = principal == null ? null : userRepository.findById(principal.id()).orElse(null);
        auditLogService.record(
                actor == null ? null : actor.getId(),
                actor == null ? principal == null ? "unknown" : principal.username() : actor.getRealName(),
                action, "ACTIVITY", activity.getId(), detail);
    }
}
