package com.example.clubactivitysignup.dto.auth;

/**
 * 登录 / 注册成功后的令牌与用户信息。
 */
public record AuthResponse(String token, String tokenType, long expiresIn, UserInfo user) {

    public static AuthResponse of(String token, long expiresIn, UserInfo user) {
        return new AuthResponse(token, "Bearer", expiresIn, user);
    }
}
