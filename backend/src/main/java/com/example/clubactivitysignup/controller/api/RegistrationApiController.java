package com.example.clubactivitysignup.controller.api;

import com.example.clubactivitysignup.common.ApiResponse;
import com.example.clubactivitysignup.common.BizException;
import com.example.clubactivitysignup.dto.registration.RegistrationCreateRequest;
import com.example.clubactivitysignup.dto.registration.RegistrationDto;
import com.example.clubactivitysignup.entity.Registration;
import com.example.clubactivitysignup.security.UserPrincipal;
import com.example.clubactivitysignup.service.RegistrationService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 报名 REST 接口：复用 RegistrationService 的业务校验与事务，页面接口保持不变。
 */
@RestController
@RequestMapping("/api/registrations")
public class RegistrationApiController {

    private final RegistrationService registrationService;

    public RegistrationApiController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    /** 报名。 */
    @PostMapping
    public ApiResponse<RegistrationDto> signup(@Valid @RequestBody RegistrationCreateRequest request,
                                               @AuthenticationPrincipal UserPrincipal principal) {
        Registration registration = registrationService.signup(
                request.activityId(), principal.id(), request.remark());
        return ApiResponse.ok("报名成功", RegistrationDto.from(registration));
    }

    /** 取消本人的报名：先判归属，越权返回 403 / code=1003。 */
    @DeleteMapping("/{id}")
    public ApiResponse<Map<String, Object>> cancel(@PathVariable Long id,
                                                   @AuthenticationPrincipal UserPrincipal principal) {
        Registration registration = registrationService.findById(id)
                .orElseThrow(() -> new BizException(404, "报名记录不存在，可能已被取消"));
        if (registration.getUser() == null || !registration.getUser().getId().equals(principal.id())) {
            throw new BizException(1003, "只能取消本人的报名记录");
        }
        registrationService.cancel(id, principal.id(), false);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", id);
        data.put("activityId", registration.getActivity() == null ? null : registration.getActivity().getId());
        return ApiResponse.ok("已取消报名", data);
    }

    /** 我的报名列表。 */
    @GetMapping("/mine")
    public ApiResponse<List<RegistrationDto>> mine(@AuthenticationPrincipal UserPrincipal principal) {
        List<RegistrationDto> list = registrationService.findByUser(principal.id())
                .stream().map(RegistrationDto::from).toList();
        return ApiResponse.ok(list);
    }
}
