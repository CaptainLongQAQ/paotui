package com.yule.admin.service.user.impl;

import com.yule.admin.common.BizException;
import com.yule.admin.common.PageResult;
import com.yule.admin.common.PageUtils;
import com.yule.admin.mapper.common.LegacyStoreMapper;
import com.yule.admin.security.AdminSession;
import com.yule.admin.service.user.UserAdminService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class UserAdminServiceImpl implements UserAdminService {

    private final LegacyStoreMapper mapper;

    public UserAdminServiceImpl(LegacyStoreMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public PageResult<Map<String, Object>> list(AdminSession session, String keyword, Integer status, Long schoolId, int pageNum, int pageSize) {
        Set<Long> campusScope = resolveCampusScope(session, schoolId);
        List<Map<String, Object>> records = mapper.listUsers().stream()
            .filter(item -> campusScope.contains(mapper.toLong(item.get("campusId"))))
            .filter(item -> mapper.containsText(item.get("userNo"), keyword)
                || mapper.containsText(item.get("nickname"), keyword)
                || mapper.containsText(item.get("phone"), keyword))
            .filter(item -> status == null || Objects.equals(mapper.toInt(item.get("status")), status))
            .sorted((a, b) -> String.valueOf(b.get("createdTime")).compareTo(String.valueOf(a.get("createdTime"))))
            .map(item -> {
                Map<String, Object> result = enrichSchoolCampus(item);
                long orderCount = mapper.listOrders().stream()
                    .filter(order -> Objects.equals(mapper.toLong(order.get("userId")), mapper.toLong(item.get("id"))))
                    .count();
                result.put("orderCount", orderCount);
                result.put("isBlacklisted", mapper.toInt(item.get("status")) == 0 ? 1 : 0);
                return result;
            })
            .collect(Collectors.toList());
        return PageUtils.page(records, pageNum, pageSize);
    }

    @Override
    public Map<String, Object> detail(AdminSession session, Long id) {
        Map<String, Object> user = mapper.getById("usr_user", id, "用户");
        requireCampusScope(session, user.get("campusId"), "无权查看该用户");
        Map<String, Object> result = enrichSchoolCampus(user);
        result.put("realnameInfo", mapper.listUserRealnames().stream()
            .filter(item -> Objects.equals(mapper.toLong(item.get("userId")), id))
            .findFirst()
            .orElse(null));
        result.put("addresses", mapper.listUserAddresses().stream()
            .filter(item -> Objects.equals(mapper.toLong(item.get("userId")), id))
            .toList());
        result.put("orders", mapper.listOrders().stream()
            .filter(item -> Objects.equals(mapper.toLong(item.get("userId")), id))
            .map(mapper::enrichOrder)
            .toList());
        result.put("complaints", mapper.listComplaints().stream()
            .filter(item -> Objects.equals(mapper.toLong(item.get("userId")), id))
            .toList());
        return result;
    }

    @Override
    public void updateStatus(AdminSession session, Long id, Integer status, String requestUri) {
        Map<String, Object> user = mapper.getById("usr_user", id, "用户");
        requireCampusScope(session, user.get("campusId"), "无权操作该用户");
        user.put("status", status);
        user.put("updatedTime", LocalDateTime.now());
        mapper.updateRecord("usr_user", id, user);
        mapper.addOperLog(session.adminId(), "用户管理", "UPDATE_USER_STATUS", requestUri, status);
    }

    @Override
    public void blacklist(AdminSession session, Long id, Integer blacklisted, String requestUri) {
        Map<String, Object> user = mapper.getById("usr_user", id, "用户");
        requireCampusScope(session, user.get("campusId"), "无权操作该用户");
        user.put("status", blacklisted != null && blacklisted == 1 ? 0 : 1);
        user.put("updatedTime", LocalDateTime.now());
        mapper.updateRecord("usr_user", id, user);
        mapper.addOperLog(session.adminId(), "用户管理", "USER_BLACKLIST", requestUri, blacklisted);
    }

    private Set<Long> resolveCampusScope(AdminSession session, Long schoolId) {
        if (session.superAdmin()) {
            if (schoolId == null) {
                return mapper.listCampuses().stream().map(item -> mapper.toLong(item.get("id"))).collect(Collectors.toSet());
            }
            if (mapper.schoolById(schoolId) == null) {
                throw new BizException(400, "学校不存在");
            }
            return mapper.campusIdsBySchoolId(schoolId).stream().collect(Collectors.toSet());
        }
        if (session.schoolId() == null) {
            return Set.of();
        }
        return mapper.campusIdsBySchoolId(session.schoolId()).stream().collect(Collectors.toSet());
    }

    private void requireCampusScope(AdminSession session, Object campusIdValue, String message) {
        Long campusId = mapper.toLong(campusIdValue);
        if (campusId == null) {
            if (session.superAdmin()) {
                return;
            }
            throw new BizException(403, message);
        }
        if (session.superAdmin()) {
            return;
        }
        if (session.schoolId() == null || !mapper.campusBelongsSchool(campusId, session.schoolId())) {
            throw new BizException(403, message);
        }
    }

    private Map<String, Object> enrichSchoolCampus(Map<String, Object> source) {
        Map<String, Object> data = mapper.cloneRecord(source);
        Long campusId = mapper.toLong(data.get("campusId"));
        if (campusId == null) {
            return data;
        }
        Map<String, Object> campus = mapper.listCampuses().stream()
            .filter(item -> Objects.equals(mapper.toLong(item.get("id")), campusId))
            .findFirst()
            .orElse(null);
        if (campus == null) {
            return data;
        }
        data.put("campusName", campus.get("campusName"));
        Long schoolId = mapper.toLong(campus.get("schoolId"));
        data.put("schoolId", schoolId);
        Map<String, Object> school = mapper.schoolById(schoolId);
        if (school != null) {
            data.put("schoolName", school.get("schoolName"));
            data.put("schoolCode", school.get("schoolCode"));
        }
        return data;
    }
}

