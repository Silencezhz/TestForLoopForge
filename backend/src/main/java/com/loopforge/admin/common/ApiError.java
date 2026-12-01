package com.loopforge.admin.common;

/**
 * 统一错误响应体 {@code { "code": "...", "message": "..." }}。
 */
public record ApiError(String code, String message) {
}
