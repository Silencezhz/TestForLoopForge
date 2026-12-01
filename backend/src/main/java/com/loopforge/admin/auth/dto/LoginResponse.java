package com.loopforge.admin.auth.dto;

public record LoginResponse(String token, long expiresIn, UserInfo user) {
}
