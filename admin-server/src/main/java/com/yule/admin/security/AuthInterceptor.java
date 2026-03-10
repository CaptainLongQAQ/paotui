package com.yule.admin.security;

import com.yule.admin.common.BizException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    public static final String SESSION_ATTR = "CURRENT_ADMIN_SESSION";

    private final AdminTokenService adminTokenService;

    public AuthInterceptor(AdminTokenService adminTokenService) {
        this.adminTokenService = adminTokenService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String uri = request.getRequestURI();
        if (uri.startsWith("/api/admin/auth/login") || "OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new BizException(401, "未登录或登录已失效");
        }
        String token = authorization.substring(7);
        AdminSession session = adminTokenService.getSession(token);
        if (session == null) {
            throw new BizException(401, "未登录或登录已失效");
        }
        request.setAttribute(SESSION_ATTR, session);
        request.setAttribute("CURRENT_ADMIN_TOKEN", token);
        return true;
    }
}
