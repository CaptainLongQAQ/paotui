package com.yule.admin.controller;

import com.yule.admin.common.BizException;
import com.yule.admin.security.AdminSession;
import com.yule.admin.security.AuthInterceptor;
import jakarta.servlet.http.HttpServletRequest;

public abstract class BaseAdminController {

    protected AdminSession currentSession(HttpServletRequest request) {
        Object value = request.getAttribute(AuthInterceptor.SESSION_ATTR);
        if (value instanceof AdminSession session) {
            return session;
        }
        throw new BizException(401, "未登录或登录已失效");
    }

    protected Long currentAdminId(HttpServletRequest request) {
        return currentSession(request).adminId();
    }
}
