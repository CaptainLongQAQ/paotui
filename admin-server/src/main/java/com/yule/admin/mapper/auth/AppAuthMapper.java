package com.yule.admin.mapper.auth;

import com.yule.admin.entity.auth.AppUserEntity;
import com.yule.admin.mapper.common.LegacyStoreMapper;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Component;

@Component
public class AppAuthMapper {

    private final LegacyStoreMapper store;

    public AppAuthMapper(LegacyStoreMapper store) {
        this.store = store;
    }

    public List<Map<String, Object>> listUsers() {
        return store.listUsers();
    }

    public AppUserEntity findUserById(Long userId) {
        return AppUserEntity.fromMap(store.getById("usr_user", userId, "用户"));
    }

    public Map<String, Object> findUserMapById(Long userId) {
        return store.getById("usr_user", userId, "用户");
    }

    public AppUserEntity findActiveUserByOpenId(String openId) {
        Map<String, Object> user = store.listUsers().stream()
            .filter(item -> active(item))
            .filter(item -> Objects.equals(String.valueOf(item.get("wechatOpenid")), openId))
            .findFirst()
            .orElse(null);
        return AppUserEntity.fromMap(user);
    }

    public AppUserEntity findActiveUserByUnionId(String unionId) {
        if (unionId == null || unionId.isBlank()) {
            return null;
        }
        Map<String, Object> user = store.listUsers().stream()
            .filter(item -> active(item))
            .filter(item -> Objects.equals(String.valueOf(item.get("wechatUnionid")), unionId))
            .findFirst()
            .orElse(null);
        return AppUserEntity.fromMap(user);
    }

    public Map<String, Object> findActiveUserMapByOpenId(String openId) {
        return store.listUsers().stream()
            .filter(this::active)
            .filter(item -> Objects.equals(String.valueOf(item.get("wechatOpenid")), openId))
            .findFirst()
            .orElse(null);
    }

    public Map<String, Object> findActiveUserMapByUnionId(String unionId) {
        if (unionId == null || unionId.isBlank()) {
            return null;
        }
        return store.listUsers().stream()
            .filter(this::active)
            .filter(item -> Objects.equals(String.valueOf(item.get("wechatUnionid")), unionId))
            .findFirst()
            .orElse(null);
    }

    public AppUserEntity insertUser(Map<String, Object> payload) {
        return AppUserEntity.fromMap(store.insertRecord("usr_user", payload));
    }

    public void updateUser(Long userId, Map<String, Object> payload) {
        store.updateRecord("usr_user", userId, payload);
    }

    public Long schoolIdByCampusId(Long campusId) {
        return store.schoolIdByCampusId(campusId);
    }

    public Map<String, Object> schoolById(Long schoolId) {
        return store.schoolById(schoolId);
    }

    public List<Map<String, Object>> listCampuses() {
        return store.listCampuses();
    }

    public List<Map<String, Object>> listRunners() {
        return store.listRunners();
    }

    public List<Map<String, Object>> listRunnerApplies() {
        return store.listRunnerApplies();
    }

    public List<Map<String, Object>> listTable(String tableName) {
        return store.listTable(tableName);
    }

    public List<Map<String, Object>> listCouponTemplates() {
        return store.listCouponTemplates();
    }

    public Map<String, Object> insertRecord(String tableName, Map<String, Object> data) {
        return store.insertRecord(tableName, data);
    }

    public Map<String, Object> record(Object... kvPairs) {
        return store.record(kvPairs);
    }

    public String nextCode(String prefix) {
        return store.nextCode(prefix);
    }

    public Integer toInt(Object value) {
        return store.toInt(value);
    }

    public Long toLong(Object value) {
        return store.toLong(value);
    }

    public LocalDateTime toLocalDateTime(Object value) {
        return store.toLocalDateTime(value);
    }

    private boolean active(Map<String, Object> item) {
        Integer status = store.toInt(item.get("status"));
        Integer deleted = store.toInt(item.get("deleted"));
        return (status == null || status == 1) && (deleted == null || deleted == 0);
    }
}
