package com.example.clubactivitysignup.controller.api;

import com.example.clubactivitysignup.common.ApiResponse;
import com.example.clubactivitysignup.common.BizException;
import com.example.clubactivitysignup.dto.activity.PageDto;
import com.example.clubactivitysignup.dto.evaluation.EvaluationResponse;
import com.example.clubactivitysignup.dto.evaluation.EvaluationUpsertRequest;
import com.example.clubactivitysignup.entity.User;
import com.example.clubactivitysignup.repository.UserRepository;
import com.example.clubactivitysignup.security.UserPrincipal;
import com.example.clubactivitysignup.service.EvaluationService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 活动评价接口：读取公开，发表需登录。
 */
@RestController
public class EvaluationApiController {

    private final EvaluationService evaluationService;
    private final UserRepository userRepository;

    public EvaluationApiController(EvaluationService evaluationService, UserRepository userRepository) {
        this.evaluationService = evaluationService;
        this.userRepository = userRepository;
    }

    @GetMapping("/api/activities/{id}/evaluations")
    public ApiResponse<PageDto<EvaluationResponse>> list(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(evaluationService.list(id, page, size));
    }

    @PostMapping("/api/activities/{id}/evaluations")
    public ApiResponse<EvaluationResponse> create(@PathVariable Long id,
                                                  @Valid @RequestBody EvaluationUpsertRequest request,
                                                  @AuthenticationPrincipal UserPrincipal principal) {
        if (principal == null) {
            throw new BizException(1002, "未登录或登录已过期，请重新登录");
        }
        User user = userRepository.findById(principal.id())
                .orElseThrow(() -> new BizException(1002, "当前用户不存在，请重新登录"));
        return ApiResponse.ok("评价成功", evaluationService.create(id, user.getId(), user.getRealName(), request));
    }
}
