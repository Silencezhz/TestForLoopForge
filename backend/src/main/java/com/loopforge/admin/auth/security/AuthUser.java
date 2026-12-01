package com.loopforge.admin.auth.security;

import java.util.List;

import com.loopforge.admin.auth.dto.UserInfo;

/**
 * 鉴权主体（由过滤器每次请求从数据库加载，保证禁用/删除即时失效）。
 */
public record AuthUser(long id, String username, String displayName, List<String> roles) {

    public UserInfo toUserInfo() {
        return new UserInfo(id, username, displayName, roles);
    }
}
