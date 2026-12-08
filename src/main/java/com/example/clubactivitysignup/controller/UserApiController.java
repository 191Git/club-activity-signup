package com.example.clubactivitysignup.controller;

import com.example.clubactivitysignup.common.Result;
import com.example.clubactivitysignup.entity.User;
import com.example.clubactivitysignup.service.UserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 用户 JSON 接口：仅输出对外可见字段，不返回密码。
 */
@RestController
@RequestMapping("/api/users")
public class UserApiController {

    private final UserService userService;

    public UserApiController(UserService userService) {
        this.userService = userService;
    }

    /** 用户列表（脱敏）。 */
    @GetMapping
    public Result<List<Map<String, Object>>> list() {
        List<Map<String, Object>> data = userService.findAll().stream()
                .map(this::toView)
                .toList();
        return Result.success("共 " + data.size() + " 位注册用户", data);
    }

    /** 单个用户（脱敏）。 */
    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return userService.findById(id)
                .map(user -> Result.success(toView(user)))
                .orElseGet(() -> Result.error(404, "用户不存在"));
    }

    private Map<String, Object> toView(User user) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("id", user.getId());
        view.put("username", user.getUsername());
        view.put("realName", user.getRealName());
        view.put("studentNo", user.getStudentNo());
        view.put("phone", user.getPhone());
        view.put("role", user.getRole() == null ? null : user.getRole().getLabel());
        view.put("createdAt", user.getCreatedAt());
        return view;
    }
}
