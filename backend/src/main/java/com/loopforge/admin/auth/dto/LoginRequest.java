package com.loopforge.admin.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

/**
 * 登录请求体。username trim 后非空且 <=64；password 非空（不 trim）且 <=128。
 */
public record LoginRequest(
        @NotBlank @Size(max = 64) String username,
        @NotEmpty @Size(max = 128) String password,
        boolean rememberMe) {
}
