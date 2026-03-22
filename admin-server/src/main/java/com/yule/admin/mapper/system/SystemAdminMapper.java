package com.yule.admin.mapper.system;

import com.yule.admin.mapper.common.LegacyStoreMapper;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class SystemAdminMapper {

    private final LegacyStoreMapper store;

    public SystemAdminMapper(LegacyStoreMapper store) {
        this.store = store;
    }

    public List<Map<String, Object>> listAdmins() {
        return store.listAdmins();
    }

    public List<Map<String, Object>> listRoles() {
        return store.listRoles();
    }

    public List<Map<String, Object>> listRoleMenus() {
        return store.listRoleMenus();
    }

    public List<Map<String, Object>> listAdminRoles() {
        return store.listAdminRoles();
    }

    public List<Map<String, Object>> listMenus() {
        return store.listMenus();
    }

    public List<Map<String, Object>> listOperLogs() {
        return store.listOperLogs();
    }

    public List<Map<String, Object>> listLoginLogs() {
        return store.listLoginLogs();
    }

    public List<Map<String, Object>> listSystemParams() {
        return store.listSystemParams();
    }

    public List<Map<String, Object>> listMessageTemplates() {
        return store.listMessageTemplates();
    }

    public List<Map<String, Object>> roleListByAdminId(Long adminId) {
        return store.roleListByAdminId(adminId);
    }

    public List<String> roleCodesByAdminId(Long adminId) {
        return store.roleCodesByAdminId(adminId);
    }

    public Map<String, Object> schoolById(Long schoolId) {
        return store.schoolById(schoolId);
    }

    public Map<String, Object> cloneRecord(Map<String, Object> source) {
        return store.cloneRecord(source);
    }

    public Map<String, Object> getById(String tableName, Long id, String label) {
        return store.getById(tableName, id, label);
    }

    public Map<String, Object> insertRecord(String tableName, Map<String, Object> payload) {
        return store.insertRecord(tableName, payload);
    }

    public void updateRecord(String tableName, Long id, Map<String, Object> payload) {
        store.updateRecord(tableName, id, payload);
    }

    public void deleteRecord(String tableName, Long id) {
        store.deleteRecord(tableName, id);
    }

    public Map<String, Object> record(Object... kvPairs) {
        return store.record(kvPairs);
    }

    public void addOperLog(Long adminId, String module, String operation, String uri, Object requestBody) {
        store.addOperLog(adminId, module, operation, uri, requestBody, true, null);
    }

    public Long toLong(Object value) {
        return store.toLong(value);
    }

    public Integer toInt(Object value) {
        return store.toInt(value);
    }
}
