package com.example.clubactivitysignup.dto.auth;

import com.example.clubactivitysignup.entity.User;

/**
 * 脱敏后的用户信息（不含密码）。
 */
public record UserInfo(Long id, String username, String realName, String studentNo,
                       String role, String roleLabel) {

    public static UserInfo from(User user) {
        return new UserInfo(
                user.getId(),
                user.getUsername(),
                user.getRealName(),
                user.getStudentNo(),
                user.getRole() == null ? null : user.getRole().name(),
                user.getRole() == null ? null : user.getRole().getLabel());
    }
}
