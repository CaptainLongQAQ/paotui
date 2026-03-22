package com.yule.admin.controller;

import com.yule.admin.common.BizException;
import com.yule.admin.mapper.common.LegacyStoreMapper;
import com.yule.admin.security.AdminSession;
import com.yule.admin.security.AuthInterceptor;
import jakarta.servlet.http.HttpServletRequest;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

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

    protected boolean isSuperAdmin(HttpServletRequest request) {
        return currentSession(request).superAdmin();
    }

    protected Long currentSchoolId(HttpServletRequest request) {
        return currentSession(request).schoolId();
    }

    protected void requireSuperAdmin(HttpServletRequest request) {
        if (!isSuperAdmin(request)) {
            throw new BizException(403, "仅超级管理员可执行该操作");
        }
    }

    protected void requireSchoolScope(HttpServletRequest request, Long schoolId, String message) {
        if (isSuperAdmin(request)) {
            return;
        }
        if (!Objects.equals(currentSchoolId(request), schoolId)) {
            throw new BizException(403, message);
        }
    }

    protected List<Long> scopedCampusIds(HttpServletRequest request, LegacyStoreMapper store) {
        if (isSuperAdmin(request)) {
            return store.listCampuses().stream().map(item -> store.toLong(item.get("id"))).toList();
        }
        Long schoolId = currentSchoolId(request);
        if (schoolId == null) {
            return List.of();
        }
        return store.campusIdsBySchoolId(schoolId);
    }

    protected Set<Long> scopedCampusIdSet(HttpServletRequest request, LegacyStoreMapper store) {
        return scopedCampusIds(request, store).stream().collect(Collectors.toSet());
    }

    protected Set<Long> resolveCampusScope(HttpServletRequest request, LegacyStoreMapper store, Long schoolId) {
        if (!isSuperAdmin(request)) {
            return scopedCampusIdSet(request, store);
        }
        if (schoolId == null) {
            return scopedCampusIdSet(request, store);
        }
        Map<String, Object> school = store.schoolById(schoolId);
        if (school == null) {
            throw new BizException(400, "学校不存在");
        }
        return store.campusIdsBySchoolId(schoolId).stream().collect(Collectors.toCollection(LinkedHashSet::new));
    }

    protected boolean inCampusScope(HttpServletRequest request, LegacyStoreMapper store, Object campusIdValue) {
        Long campusId = store.toLong(campusIdValue);
        if (campusId == null) {
            return isSuperAdmin(request);
        }
        if (isSuperAdmin(request)) {
            return true;
        }
        Long schoolId = currentSchoolId(request);
        return schoolId != null && store.campusBelongsSchool(campusId, schoolId);
    }

    protected void requireCampusScope(HttpServletRequest request, LegacyStoreMapper store, Object campusIdValue, String message) {
        if (!inCampusScope(request, store, campusIdValue)) {
            throw new BizException(403, message);
        }
    }

    protected Map<String, Object> enrichSchoolCampus(LegacyStoreMapper store, Map<String, Object> source) {
        Map<String, Object> data = store.cloneRecord(source);
        Long campusId = store.toLong(data.get("campusId"));
        if (campusId == null) {
            return data;
        }
        Map<String, Object> campus = store.listCampuses().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("id")), campusId))
            .findFirst()
            .orElse(null);
        if (campus == null) {
            return data;
        }
        data.put("campusName", campus.get("campusName"));
        Long schoolId = store.toLong(campus.get("schoolId"));
        data.put("schoolId", schoolId);
        Map<String, Object> school = store.schoolById(schoolId);
        if (school != null) {
            data.put("schoolName", school.get("schoolName"));
            data.put("schoolCode", school.get("schoolCode"));
        }
        return data;
    }
}
