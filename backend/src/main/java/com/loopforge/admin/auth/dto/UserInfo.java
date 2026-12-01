package com.loopforge.admin.auth.dto;

import java.util.List;

import com.loopforge.admin.user.SysUser;

public record UserInfo(long id, String username, String displayName, List<String> roles) {

    public static UserInfo from(SysUser user) {
        return new UserInfo(user.getId(), user.getUsername(), user.getDisplayName(), user.getRoles());
    }
}
