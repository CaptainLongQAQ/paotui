package com.yule.admin.mapper.auth;

import com.yule.admin.entity.auth.SysAdminEntity;
import com.yule.admin.mapper.common.LegacyStoreMapper;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Component;

@Component
public class AdminAuthMapper {

    private final LegacyStoreMapper store;

    public AdminAuthMapper(LegacyStoreMapper store) {
        this.store = store;
    }

    public SysAdminEntity findByUsername(String username) {
        Map<String, Object> admin = store.listAdmins().stream()
            .filter(item -> username.equals(item.get("username")))
            .findFirst()
            .orElse(null);
        return SysAdminEntity.fromMap(admin);
    }

    public SysAdminEntity findById(Long adminId) {
        return SysAdminEntity.fromMap(store.getById("sys_admin", adminId, "管理员"));
    }

    public void updateAdminLoginInfo(Long adminId, LocalDateTime loginTime) {
        Map<String, Object> admin = store.getById("sys_admin", adminId, "管理员");
        admin.put("lastLoginTime", loginTime);
        admin.put("updatedTime", loginTime);
        store.updateRecord("sys_admin", adminId, admin);
    }

    public void updateAdminPassword(Long adminId, String newPassword) {
        Map<String, Object> admin = store.getById("sys_admin", adminId, "管理员");
        admin.put("password", newPassword);
        admin.put("updatedTime", LocalDateTime.now());
        store.updateRecord("sys_admin", adminId, admin);
    }

    public List<String> roleCodesByAdminId(Long adminId) {
        return store.roleCodesByAdminId(adminId);
    }

    public List<Map<String, Object>> menuListByAdminId(Long adminId) {
        return store.menuListByAdminId(adminId);
    }

    public Map<String, Object> schoolById(Long schoolId) {
        return store.schoolById(schoolId);
    }

    public Long firstSchoolId() {
        return store.listSchools().stream()
            .map(item -> store.toLong(item.get("id")))
            .filter(Objects::nonNull)
            .findFirst()
            .orElse(null);
    }

    public void addLoginLog(Long adminId, String username, boolean success, String failReason) {
        store.addLoginLog(adminId, username, success, failReason);
    }

    public void addOperLog(Long adminId, String module, String operation, String uri, Object requestBody) {
        store.addOperLog(adminId, module, operation, uri, requestBody, true, null);
    }
}
