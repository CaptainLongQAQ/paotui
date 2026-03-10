package com.yule.admin.controller;

import com.yule.admin.common.BizException;
import com.yule.admin.security.AppAuthInterceptor;
import com.yule.admin.security.AppSession;
import com.yule.admin.store.InMemoryDataStore;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public abstract class BaseAppController {

    protected AppSession currentSession(HttpServletRequest request) {
        Object value = request.getAttribute(AppAuthInterceptor.SESSION_ATTR);
        if (value instanceof AppSession session) {
            return session;
        }
        throw new BizException(401, "未登录或登录已失效");
    }

    protected Long currentUserId(HttpServletRequest request) {
        return currentSession(request).userId();
    }

    protected Map<String, Object> currentUser(HttpServletRequest request, InMemoryDataStore store) {
        return store.getById("usr_user", currentUserId(request), "用户");
    }

    protected Map<String, Object> currentRunnerProfile(HttpServletRequest request, InMemoryDataStore store) {
        return store.listRunners().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("userId")), currentUserId(request)))
            .filter(item -> active(item, store))
            .findFirst()
            .orElse(null);
    }

    protected Map<String, Object> requireRunnerProfile(HttpServletRequest request, InMemoryDataStore store) {
        Map<String, Object> profile = currentRunnerProfile(request, store);
        if (profile == null) {
            throw new BizException(400, "当前用户还不是跑腿员");
        }
        return profile;
    }

    protected boolean active(Map<String, Object> item, InMemoryDataStore store) {
        Integer status = store.toInt(item.get("status"));
        Integer deleted = store.toInt(item.get("deleted"));
        return (status == null || status == 1) && (deleted == null || deleted == 0);
    }

    protected String normalizeBizType(String bizType) {
        return bizType == null ? "express" : bizType.trim().toLowerCase(Locale.ROOT);
    }

    protected Map<String, Object> serviceTypeByBizType(InMemoryDataStore store, String bizType) {
        String serviceCode = normalizeBizType(bizType).toUpperCase(Locale.ROOT);
        return store.listServiceTypes().stream()
            .filter(item -> active(item, store))
            .filter(item -> serviceCode.equalsIgnoreCase(String.valueOf(item.get("serviceCode"))))
            .findFirst()
            .orElseThrow(() -> new BizException("服务类型不存在"));
    }
}