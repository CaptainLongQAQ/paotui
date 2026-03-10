package com.yule.admin.security;

import com.yule.admin.common.BizException;
import com.yule.admin.store.InMemoryDataStore;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Map;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AppAuthInterceptor implements HandlerInterceptor {

    public static final String SESSION_ATTR = "CURRENT_APP_SESSION";

    private final AppTokenService appTokenService;
    private final InMemoryDataStore store;

    public AppAuthInterceptor(AppTokenService appTokenService, InMemoryDataStore store) {
        this.appTokenService = appTokenService;
        this.store = store;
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
        AppSession demoSession = resolveDemoSession();
        if (demoSession != null) {
            request.setAttribute(SESSION_ATTR, demoSession);
            request.setAttribute("CURRENT_APP_TOKEN", "DEMO_AUTO_LOGIN");
            return true;
        }
        throw new BizException(401, "未登录或登录已失效");
    }

    private AppSession resolveDemoSession() {
        Map<String, Object> user = store.listUsers().stream()
            .filter(this::isActive)
            .filter(item -> "student".equals(String.valueOf(item.get("userType"))))
            .findFirst()
            .orElseGet(() -> store.listUsers().stream().filter(this::isActive).findFirst().orElse(null));
        if (user == null) {
            return null;
        }
        return new AppSession(store.toLong(user.get("id")), String.valueOf(user.get("nickname")), String.valueOf(user.get("phone")));
    }

    private boolean isActive(Map<String, Object> item) {
        return store.toInt(item.get("status")) == 1 && !Integer.valueOf(1).equals(store.toInt(item.get("deleted")));
    }
}