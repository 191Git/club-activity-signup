package com.example.clubactivitysignup.common;

/**
 * 业务异常：带业务码，由全局异常处理器转换为对应 HTTP 状态与 JSON 响应。
 */
public class BizException extends RuntimeException {

    private final int code;

    public BizException(int code, String message) {
        super(message);
        this.code = code;
    }

    public BizException(String message) {
        this(400, message);
    }

    public int getCode() {
        return code;
    }
}
