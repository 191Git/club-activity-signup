package com.example.clubactivitysignup.security;

import com.example.clubactivitysignup.entity.UserRole;

/**
 * 认证后的登录主体（不暴露实体与密码字段）。
 */
public record UserPrincipal(Long id, String username, UserRole role) {
}
