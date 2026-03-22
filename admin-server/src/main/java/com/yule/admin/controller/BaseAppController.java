package com.yule.admin.controller;

import com.yule.admin.common.BizException;
import com.yule.admin.mapper.common.LegacyStoreMapper;
import com.yule.admin.security.AppAuthInterceptor;
import com.yule.admin.security.AppSession;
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

    protected Map<String, Object> currentUser(HttpServletRequest request, LegacyStoreMapper store) {
        return store.getById("usr_user", currentUserId(request), "用户");
    }

    protected Long currentCampusId(HttpServletRequest request, LegacyStoreMapper store) {
        Map<String, Object> user = currentUser(request, store);
        return store.toLong(user.get("campusId"));
    }

    protected Long currentSchoolId(HttpServletRequest request, LegacyStoreMapper store) {
        Long sessionSchoolId = currentSession(request).schoolId();
        if (sessionSchoolId != null) {
            return sessionSchoolId;
        }
        Long campusId = currentCampusId(request, store);
        if (campusId == null) {
            return null;
        }
        return store.schoolIdByCampusId(campusId);
    }

    protected void requireSchoolCampusSelected(HttpServletRequest request, LegacyStoreMapper store) {
        Long schoolId = currentSchoolId(request, store);
        Long campusId = currentCampusId(request, store);
        if (schoolId == null || campusId == null) {
            throw new BizException(409, "请先选择学校和校区");
        }
    }

    protected void ensureCampusInSchool(LegacyStoreMapper store, Long schoolId, Long campusId) {
        if (schoolId == null || campusId == null || !store.campusBelongsSchool(campusId, schoolId)) {
            throw new BizException(400, "校区不属于当前学校");
        }
    }

    protected Map<String, Object> currentRunnerProfile(HttpServletRequest request, LegacyStoreMapper store) {
        return store.listRunners().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("userId")), currentUserId(request)))
            .filter(item -> active(item, store))
            .findFirst()
            .orElse(null);
    }

    protected Map<String, Object> requireRunnerProfile(HttpServletRequest request, LegacyStoreMapper store) {
        Map<String, Object> profile = currentRunnerProfile(request, store);
        if (profile == null) {
            throw new BizException(400, "当前用户还不是跑腿员");
        }
        return profile;
    }

    protected boolean active(Map<String, Object> item, LegacyStoreMapper store) {
        Integer status = store.toInt(item.get("status"));
        Integer deleted = store.toInt(item.get("deleted"));
        return (status == null || status == 1) && (deleted == null || deleted == 0);
    }

    protected String normalizeBizType(String bizType) {
        return bizType == null ? "express" : bizType.trim().toLowerCase(Locale.ROOT);
    }

    protected Map<String, Object> serviceTypeByBizType(LegacyStoreMapper store, String bizType) {
        String serviceCode = normalizeBizType(bizType).toUpperCase(Locale.ROOT);
        return store.listServiceTypes().stream()
            .filter(item -> active(item, store))
            .filter(item -> serviceCode.equalsIgnoreCase(String.valueOf(item.get("serviceCode"))))
            .findFirst()
            .orElseThrow(() -> new BizException("服务类型不存在"));
    }
}
