package com.example.clubactivitysignup.controller.api;

import com.example.clubactivitysignup.common.ApiResponse;
import com.example.clubactivitysignup.common.BizException;
import com.example.clubactivitysignup.dto.activity.PageDto;
import com.example.clubactivitysignup.dto.social.BlockRequest;
import com.example.clubactivitysignup.dto.social.BlockedUserDto;
import com.example.clubactivitysignup.dto.social.ReportHandleRequest;
import com.example.clubactivitysignup.dto.social.ReportItemDto;
import com.example.clubactivitysignup.entity.ReportStatus;
import com.example.clubactivitysignup.entity.User;
import com.example.clubactivitysignup.repository.UserRepository;
import com.example.clubactivitysignup.security.UserPrincipal;
import com.example.clubactivitysignup.service.ModerationService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 拉黑与举报处理接口。
 */
@RestController
public class ModerationApiController {

    private final ModerationService moderationService;
    private final UserRepository userRepository;

    public ModerationApiController(ModerationService moderationService, UserRepository userRepository) {
        this.moderationService = moderationService;
        this.userRepository = userRepository;
    }

    @PostMapping("/api/blocks")
    public ApiResponse<Void> block(@Valid @RequestBody BlockRequest request,
                                   @AuthenticationPrincipal UserPrincipal principal) {
        moderationService.block(requireUserId(principal), request.userId());
        return ApiResponse.ok("已拉黑", null);
    }

    @DeleteMapping("/api/blocks/{userId}")
    public ApiResponse<Void> unblock(@PathVariable Long userId,
                                     @AuthenticationPrincipal UserPrincipal principal) {
        moderationService.unblock(requireUserId(principal), userId);
        return ApiResponse.ok("已解除拉黑", null);
    }

    @GetMapping("/api/blocks")
    public ApiResponse<List<BlockedUserDto>> blocked(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(moderationService.blockedList(requireUserId(principal)));
    }

    @GetMapping("/api/admin/reports")
    @PreAuthorize("hasAnyRole('ADMIN', 'SCHOOL', 'SUPER_ADMIN')")
    public ApiResponse<PageDto<ReportItemDto>> reports(
            @RequestParam(required = false) ReportStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(moderationService.reports(status, page, size));
    }

    @PostMapping("/api/admin/reports/{id}/handle")
    @PreAuthorize("hasAnyRole('ADMIN', 'SCHOOL', 'SUPER_ADMIN')")
    public ApiResponse<Void> handle(@PathVariable Long id,
                                    @RequestBody ReportHandleRequest request,
                                    @AuthenticationPrincipal UserPrincipal principal) {
        User handler = requireUser(principal);
        moderationService.handle(id, request, handler.getId(), handler.getRealName());
        return ApiResponse.ok("已处理", null);
    }

    private Long requireUserId(UserPrincipal principal) {
        return requireUser(principal).getId();
    }

    private User requireUser(UserPrincipal principal) {
        if (principal == null) {
            throw new BizException(1002, "未登录或登录已过期，请重新登录");
        }
        return userRepository.findById(principal.id())
                .orElseThrow(() -> new BizException(1002, "当前用户不存在，请重新登录"));
    }
}
