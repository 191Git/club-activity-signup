package com.example.clubactivitysignup.service;

/**
 * 业务校验异常：用于把"名额已满 / 已报名 / 账号已存在"等可预期错误提示给用户。
 */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }
}
