package com.yule.admin.security;

import com.yule.admin.common.BizException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AppAuthInterceptor implements HandlerInterceptor {

    public static final String SESSION_ATTR = "CURRENT_APP_SESSION";

    private final AppTokenService appTokenService;

    public AppAuthInterceptor(AppTokenService appTokenService) {
        this.appTokenService = appTokenService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String uri = request.getRequestURI();
        if (!uri.startsWith("/api/app") || "OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        if (uri.startsWith("/api/app/auth/wechat-login") || uri.startsWith("/api/app/public/")) {
            return true;
        }
        String authorization = request.getHeader("Authorization");
        if (authorization != null && authorization.startsWith("Bearer ")) {
            String token = authorization.substring(7);
            AppSession session = appTokenService.getSession(token);
            if (session != null) {
                request.setAttribute(SESSION_ATTR, session);
                request.setAttribute("CURRENT_APP_TOKEN", token);
                return true;
            }
        }
        throw new BizException(401, "未登录或登录已失效");
    }
}
