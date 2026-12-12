package com.example.clubactivitysignup.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 注册请求体。
 */
public record RegisterRequest(
        @NotBlank(message = "账号不能为空")
        @Size(min = 3, max = 20, message = "账号长度需在 3-20 个字符之间")
        String username,

        @NotBlank(message = "密码不能为空")
        @Size(min = 6, max = 30, message = "密码长度需在 6-30 个字符之间")
        String password,

        @NotBlank(message = "姓名不能为空")
        @Size(max = 50, message = "姓名过长")
        String realName,

        @Size(max = 30, message = "学号过长")
        String studentNo,

        @Size(max = 20, message = "联系电话过长")
        String phone
) {
}
