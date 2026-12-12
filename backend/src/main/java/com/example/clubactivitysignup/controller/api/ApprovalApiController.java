package com.example.clubactivitysignup.controller.api;

import com.example.clubactivitysignup.common.ApiResponse;
import com.example.clubactivitysignup.dto.activity.ActivityDetailDto;
import com.example.clubactivitysignup.dto.approval.ApproveRequest;
import com.example.clubactivitysignup.dto.approval.RejectRequest;
import com.example.clubactivitysignup.entity.Activity;
import com.example.clubactivitysignup.service.ActivityService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 学校审批 REST 接口（P5）：待审批 / 已处理列表，通过 / 驳回。
 * <p>学校审批员只改审批状态与意见，不修改活动内容。</p>
 */
@RestController
@RequestMapping("/api/approvals")
@PreAuthorize("hasRole('SCHOOL')")
public class ApprovalApiController {

    private final ActivityService activityService;

    public ApprovalApiController(ActivityService activityService) {
        this.activityService = activityService;
    }

    /** 待审批列表（PENDING）。 */
    @GetMapping("/pending")
    public ApiResponse<List<ActivityDetailDto>> pending() {
        List<ActivityDetailDto> data = activityService.findPending().stream()
                .map(ActivityDetailDto::from)
                .toList();
        return ApiResponse.ok(data);
    }

    /** 已处理列表（APPROVED / PUBLISHED / REJECTED）。 */
    @GetMapping("/processed")
    public ApiResponse<List<ActivityDetailDto>> processed() {
        List<ActivityDetailDto> data = activityService.findProcessed().stream()
                .map(ActivityDetailDto::from)
                .toList();
        return ApiResponse.ok(data);
    }

    /** 审批通过：意见选填，没带请求体也能通过。 */
    @PostMapping("/{id}/approve")
    public ApiResponse<ActivityDetailDto> approve(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) ApproveRequest request) {
        String remark = request == null ? null : request.remark();
        Activity activity = activityService.approve(id, remark);
        return ApiResponse.ok("审批通过", ActivityDetailDto.from(activity));
    }

    /** 驳回：原因必填，空字符串由 Bean Validation 返回 400。 */
    @PostMapping("/{id}/reject")
    public ApiResponse<ActivityDetailDto> reject(
            @PathVariable Long id,
            @Valid @RequestBody RejectRequest request) {
        Activity activity = activityService.reject(id, request.remark());
        return ApiResponse.ok("已驳回", ActivityDetailDto.from(activity));
    }
}
