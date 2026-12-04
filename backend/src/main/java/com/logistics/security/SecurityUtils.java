package com.logistics.security;

import com.logistics.common.BizException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * 当前登录用户工具
 */
public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static LoginUser current() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof LoginUser)) {
            throw new BizException(401, "未登录或登录已过期");
        }
        return (LoginUser) auth.getPrincipal();
    }

    public static Long currentUserId() {
        return current().getId();
    }

    public static String currentUsername() {
        return current().getUsername();
    }

    public static boolean hasRole(String role) {
        return current().getRoles().contains(role);
    }

    public static boolean isAdmin() {
        return hasRole("ADMIN");
    }
}
