package com.loopforge.admin.common;

import org.springframework.http.HttpStatus;

/**
 * 统一错误码（与需求契约冻结一致）。
 */
public enum ErrorCode {
    BAD_REQUEST("AUTH_BAD_REQUEST", HttpStatus.BAD_REQUEST, "用户名和密码不能为空"),
    INVALID_CREDENTIALS("AUTH_INVALID_CREDENTIALS", HttpStatus.UNAUTHORIZED, "账号或密码错误"),
    UNAUTHORIZED("AUTH_UNAUTHORIZED", HttpStatus.UNAUTHORIZED, "未登录或登录已过期"),
    TOO_MANY_ATTEMPTS("AUTH_TOO_MANY_ATTEMPTS", HttpStatus.TOO_MANY_REQUESTS, "尝试次数过多，请稍后再试"),
    INTERNAL_ERROR("AUTH_INTERNAL_ERROR", HttpStatus.INTERNAL_SERVER_ERROR, "系统繁忙，请稍后再试");

    private final String code;
    private final HttpStatus status;
    private final String message;

    ErrorCode(String code, HttpStatus status, String message) {
        this.code = code;
        this.status = status;
        this.message = message;
    }

    public String getCode() {
        return code;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getMessage() {
        return message;
    }
}
