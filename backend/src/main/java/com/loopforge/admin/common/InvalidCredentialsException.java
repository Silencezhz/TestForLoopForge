package com.loopforge.admin.common;

/**
 * 凭据错误 / 账号禁用 / 账号不存在，统一映射 401 AUTH_INVALID_CREDENTIALS。
 */
public class InvalidCredentialsException extends AuthException {

    public InvalidCredentialsException() {
        super(ErrorCode.INVALID_CREDENTIALS);
    }
}
