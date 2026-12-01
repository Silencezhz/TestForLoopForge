package com.loopforge.admin.auth.service;

import org.springframework.stereotype.Component;

import com.loopforge.admin.config.AppProperties;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 客户端 IP 取用：默认 {@code getRemoteAddr()}；仅当信任转发头时解析 X-Forwarded-For 首个地址。
 */
@Component
public class ClientIpResolver {

    private final AppProperties appProperties;

    public ClientIpResolver(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    public String resolve(HttpServletRequest request) {
        String ip = request.getRemoteAddr();
        if (appProperties.isTrustForwardedHeaders()) {
            String xff = request.getHeader("X-Forwarded-For");
            if (xff != null && !xff.isBlank()) {
                String first = xff.split(",")[0].trim();
                if (!first.isEmpty()) {
                    ip = first;
                }
            }
        }
        return ip != null && ip.length() > 64 ? ip.substring(0, 64) : ip;
    }
}
