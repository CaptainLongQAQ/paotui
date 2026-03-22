package com.yule.admin.security;

import com.yule.admin.common.BizException;
import com.yule.admin.mapper.auth.AdminAuthMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    public static final String SESSION_ATTR = "CURRENT_ADMIN_SESSION";

    private final AdminTokenService adminTokenService;
    private final AdminAuthMapper adminAuthMapper;
    private final List<PermissionRule> permissionRules = List.of(
        new PermissionRule("/api/admin/dashboard", "dashboard:view"),
        new PermissionRule("/api/admin/users", "user:view"),
        new PermissionRule("/api/admin/runner-applies", "runner:view"),
        new PermissionRule("/api/admin/runners", "runner:view"),
        new PermissionRule("/api/admin/orders", "order:view"),
        new PermissionRule("/api/admin/complaints", "complaint:view"),
        new PermissionRule("/api/admin/payments", "finance:view"),
        new PermissionRule("/api/admin/refunds", "finance:view"),
        new PermissionRule("/api/admin/runner-incomes", "finance:view"),
        new PermissionRule("/api/admin/withdraws", "finance:view"),
        new PermissionRule("/api/admin/schools", "config:view"),
        new PermissionRule("/api/admin/campuses", "config:view"),
        new PermissionRule("/api/admin/areas", "config:view"),
        new PermissionRule("/api/admin/buildings", "config:view"),
        new PermissionRule("/api/admin/service-types", "config:view"),
        new PermissionRule("/api/admin/pricing-rules", "config:view"),
        new PermissionRule("/api/admin/notices", "config:view"),
        new PermissionRule("/api/admin/banners", "config:view"),
        new PermissionRule("/api/admin/coupon-templates", "coupon:view"),
        new PermissionRule("/api/admin/coupon-users", "coupon:view"),
        new PermissionRule("/api/admin/lottery", "coupon:view"),
        new PermissionRule("/api/admin/system", "system:view")
    );

    public AuthInterceptor(AdminTokenService adminTokenService, AdminAuthMapper adminAuthMapper) {
        this.adminTokenService = adminTokenService;
        this.adminAuthMapper = adminAuthMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String uri = request.getRequestURI();
        if (uri.startsWith("/api/admin/auth/login")
            || uri.startsWith("/api/admin/auth/captcha")
            || "OPTIONS".equalsIgnoreCase(request.getMethod())) {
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

        if (session.superAdmin()) {
            return true;
        }
        String requiredPermission = resolveRequiredPermission(uri);
        if (requiredPermission == null) {
            return true;
        }
        Set<String> permissionCodes = resolvePermissionCodes(session.adminId());
        if (!permissionCodes.contains(requiredPermission)) {
            throw new BizException(403, "无权限访问该资源");
        }
        return true;
    }

    private String resolveRequiredPermission(String uri) {
        for (PermissionRule rule : permissionRules) {
            if (rule.matches(uri)) {
                return rule.permissionCode();
            }
        }
        return null;
    }

    private Set<String> resolvePermissionCodes(Long adminId) {
        Set<String> codes = new LinkedHashSet<>();
        adminAuthMapper.menuListByAdminId(adminId).forEach(menu -> {
            Object permissionCode = menu.get("permissionCode");
            if (permissionCode != null && !String.valueOf(permissionCode).isBlank()) {
                codes.add(String.valueOf(permissionCode));
            }
        });
        return codes;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Accessors(fluent = true)
    private static class PermissionRule {

        private String prefix;
        private String permissionCode;

        private boolean matches(String uri) {
            return uri != null && uri.startsWith(prefix);
        }
    }
}
