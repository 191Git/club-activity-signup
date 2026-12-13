package com.example.clubactivitysignup.controller.api;

import com.example.clubactivitysignup.common.ApiResponse;
import com.example.clubactivitysignup.common.BizException;
import com.example.clubactivitysignup.dto.social.CelebrationDto;
import com.example.clubactivitysignup.dto.social.CelebrationRequest;
import com.example.clubactivitysignup.security.UserPrincipal;
import com.example.clubactivitysignup.service.CelebrationService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 期待/撒花：点击需登录，计数公开。
 */
@RestController
public class CelebrationApiController {

    private final CelebrationService celebrationService;

    public CelebrationApiController(CelebrationService celebrationService) {
        this.celebrationService = celebrationService;
    }

    @PostMapping("/api/activities/{id}/celebrate")
    public ApiResponse<CelebrationDto> click(@PathVariable Long id,
                                             @Valid @RequestBody CelebrationRequest request,
                                             @AuthenticationPrincipal UserPrincipal principal) {
        if (principal == null) {
            throw new BizException(1002, "未登录或登录已过期，请重新登录");
        }
        return ApiResponse.ok(celebrationService.click(id, principal.id(), request.type()));
    }

    @GetMapping("/api/activities/{id}/celebrate/count")
    public ApiResponse<CelebrationDto> count(@PathVariable Long id) {
        return ApiResponse.ok(celebrationService.counts(id));
    }
}
