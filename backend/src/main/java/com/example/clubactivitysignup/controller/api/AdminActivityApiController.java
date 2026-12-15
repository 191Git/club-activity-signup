package com.example.clubactivitysignup.controller.api;

import com.example.clubactivitysignup.common.ApiResponse;
import com.example.clubactivitysignup.common.BizException;
import com.example.clubactivitysignup.dto.activity.ActivityDetailDto;
import com.example.clubactivitysignup.dto.activity.PageDto;
import com.example.clubactivitysignup.dto.admin.ActivityUpsertRequest;
import com.example.clubactivitysignup.entity.Activity;
import com.example.clubactivitysignup.entity.ActivityStatus;
import com.example.clubactivitysignup.entity.User;
import com.example.clubactivitysignup.repository.UserRepository;
import com.example.clubactivitysignup.security.UserPrincipal;
import com.example.clubactivitysignup.service.ActivityService;
import com.example.clubactivitysignup.service.AuditLogService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端活动 REST 接口（P5）：全部状态列表 + CRUD + 提交 / 撤回 / 发布状态流转。
 * <p>成功写操作会写入 audit_logs；失败/越权由异常处理，不写审计。</p>
 */
@RestController
@RequestMapping("/api/admin/activities")
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class AdminActivityApiController {

    private static final int MAX_PAGE_SIZE = 50;

    private final ActivityService activityService;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    public AdminActivityApiController(ActivityService activityService, UserRepository userRepository,
                                      AuditLogService auditLogService) {
        this.activityService = activityService;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
    }

    /** 管理端分页列表：包含草稿、待审批、已驳回等全部状态。 */
    @GetMapping
    public ApiResponse<PageDto<ActivityDetailDto>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) ActivityStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Page<Activity> result = activityService.searchForManagement(keyword, status, safePage, safeSize);
        return ApiResponse.ok(PageDto.of(result, ActivityDetailDto::from));
    }

    /** 管理员查看活动完整详情（草稿 / 待审批等全部状态均可看，含审批意见与图片）。 */
    @GetMapping("/{id}")
    public ApiResponse<ActivityDetailDto> detail(@PathVariable Long id) {
        Activity activity = activityService.findById(id)
                .orElseThrow(() -> new BizException(404, "活动不存在或已被删除"));
        return ApiResponse.ok(ActivityDetailDto.from(activity));
    }

    /** 新建活动：落库为草稿，提交人取当前登录用户（不信任前端传来的 userId）。 */
    @PostMapping
    public ApiResponse<ActivityDetailDto> create(
            @Valid @RequestBody ActivityUpsertRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        validateTimeRange(request);
        Activity form = new Activity();
        applyFields(form, request);
        form.setAllowTeam(request.allowTeam() != null ? request.allowTeam() : true);
        User applicant = currentUser(principal);
        Activity created = activityService.create(form, applicant);
        audit(applicant, "CREATE_ACTIVITY", created.getId(), created.getTitle());
        return ApiResponse.ok("创建成功", ActivityDetailDto.from(created));
    }

    /** 修改活动：未传 status / allowTeam 时沿用原值；待审批期间由 Service 拒绝。 */
    @PutMapping("/{id}")
    public ApiResponse<ActivityDetailDto> update(
            @PathVariable Long id,
            @Valid @RequestBody ActivityUpsertRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        validateTimeRange(request);
        Activity existing = activityService.findById(id)
                .orElseThrow(() -> new BizException(404, "要修改的活动不存在，可能已被删除"));
        Activity form = new Activity();
        applyFields(form, request);
        // 未传 college / leaders 时沿用原值，避免编辑时被清空
        if (request.college() == null) {
            form.setCollege(existing.getCollege());
        }
        if (request.leaders() == null) {
            form.setLeaders(existing.getLeaders());
        }
        if (request.coverUrl() == null) {
            form.setCoverUrl(existing.getCoverUrl());
        }
        if (request.stampUrl() == null) {
            form.setStampUrl(existing.getStampUrl());
        }
        form.setStatus(request.status() != null ? request.status() : existing.getStatus());
        form.setAllowTeam(request.allowTeam() != null ? request.allowTeam() : existing.isAllowTeam());
        Activity updated = activityService.update(id, form);
        audit(currentUser(principal), "UPDATE_ACTIVITY", updated.getId(), updated.getTitle());
        return ApiResponse.ok("修改成功", ActivityDetailDto.from(updated));
    }

    /** 删除活动：连带报名记录，待审批期间由 Service 拒绝。 */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id,
                                    @AuthenticationPrincipal UserPrincipal principal) {
        Activity existing = activityService.findById(id)
                .orElseThrow(() -> new BizException(404, "要删除的活动不存在，可能已被删除"));
        User actor = currentUser(principal);
        activityService.delete(id);
        audit(actor, "DELETE_ACTIVITY", id, existing.getTitle());
        return ApiResponse.ok(null);
    }

    /** 提交学校审批：仅 DRAFT / REJECTED 可提交。 */
    @PostMapping("/{id}/submit")
    public ApiResponse<ActivityDetailDto> submit(@PathVariable Long id,
                                                 @AuthenticationPrincipal UserPrincipal principal) {
        Activity result = activityService.submit(id);
        audit(currentUser(principal), "SUBMIT_ACTIVITY", result.getId(), result.getTitle());
        return ApiResponse.ok("已提交学校审批", ActivityDetailDto.from(result));
    }

    /** 撤回审批申请：仅 PENDING 可撤回。 */
    @PostMapping("/{id}/withdraw")
    public ApiResponse<ActivityDetailDto> withdraw(@PathVariable Long id,
                                                   @AuthenticationPrincipal UserPrincipal principal) {
        Activity result = activityService.withdraw(id);
        audit(currentUser(principal), "WITHDRAW_ACTIVITY", result.getId(), result.getTitle());
        return ApiResponse.ok("已撤回审批申请", ActivityDetailDto.from(result));
    }

    /** 发布上线：仅学校审批通过（APPROVED）后可发布。 */
    @PostMapping("/{id}/publish")
    public ApiResponse<ActivityDetailDto> publish(@PathVariable Long id,
                                                  @AuthenticationPrincipal UserPrincipal principal) {
        Activity result = activityService.publish(id);
        audit(currentUser(principal), "PUBLISH_ACTIVITY", result.getId(), result.getTitle());
        return ApiResponse.ok("活动已发布", ActivityDetailDto.from(result));
    }

    // ---------------- 内部辅助 ----------------

    private void audit(User actor, String action, Long targetId, String detail) {
        auditLogService.record(actor.getId(), actor.getRealName(), action, "ACTIVITY", targetId, detail);
    }

    private void applyFields(Activity form, ActivityUpsertRequest request) {
        form.setTitle(request.title());
        form.setCategory(request.category());
        form.setOrganizer(request.organizer());
        form.setLocation(request.location());
        form.setStartTime(request.startTime());
        form.setEndTime(request.endTime());
        form.setCapacity(request.capacity());
        form.setDescription(request.description());
        form.setCollege(request.college());
        form.setLeaders(request.leaders());
        form.setCoverUrl(normalizeUploadUrl(request.coverUrl(), "活动背景图"));
        form.setStampUrl(normalizeUploadUrl(request.stampUrl(), "盖章图片"));
    }

    /** 图片地址只接受本站上传接口返回的 /uploads/ 路径。 */
    private String normalizeUploadUrl(String url, String label) {
        if (url == null) {
            return null;
        }
        String trimmed = url.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (!trimmed.startsWith("/uploads/")) {
            throw new BizException(400, label + "地址不合法");
        }
        return trimmed;
    }

    private void validateTimeRange(ActivityUpsertRequest request) {
        if (request.startTime() != null && request.endTime() != null
                && !request.endTime().isAfter(request.startTime())) {
            throw new BizException(400, "结束时间必须晚于开始时间");
        }
    }

    private User currentUser(UserPrincipal principal) {
        if (principal == null) {
            throw new BizException(1002, "未登录或登录已过期，请重新登录");
        }
        return userRepository.findById(principal.id())
                .orElseThrow(() -> new BizException(1002, "当前用户不存在，请重新登录"));
    }
}
