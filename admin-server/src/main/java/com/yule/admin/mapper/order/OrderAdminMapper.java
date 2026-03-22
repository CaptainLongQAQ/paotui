package com.yule.admin.mapper.order;

import com.yule.admin.mapper.common.LegacyStoreMapper;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class OrderAdminMapper {

    private final LegacyStoreMapper store;

    public OrderAdminMapper(LegacyStoreMapper store) {
        this.store = store;
    }

    public List<Map<String, Object>> listOrders() {
        return store.listOrders();
    }

    public List<Map<String, Object>> listPayments() {
        return store.listPayments();
    }

    public List<Map<String, Object>> listRefunds() {
        return store.listRefunds();
    }

    public List<Map<String, Object>> listComplaints() {
        return store.listComplaints();
    }

    public List<Map<String, Object>> orderLogsByOrderId(Long orderId) {
        return store.orderLogsByOrderId(orderId);
    }

    public List<Long> campusIdsBySchoolId(Long schoolId) {
        return store.campusIdsBySchoolId(schoolId);
    }

    public List<Map<String, Object>> listCampuses() {
        return store.listCampuses();
    }

    public Map<String, Object> schoolById(Long schoolId) {
        return store.schoolById(schoolId);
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

    public Map<String, Object> enrichOrder(Map<String, Object> source) {
        return store.enrichOrder(source);
    }

    public Map<String, Object> cloneRecord(Map<String, Object> source) {
        return store.cloneRecord(source);
    }

    public Map<String, Object> record(Object... kvPairs) {
        return store.record(kvPairs);
    }

    public boolean containsText(Object source, String keyword) {
        return store.containsText(source, keyword);
    }

    public Long toLong(Object value) {
        return store.toLong(value);
    }

    public Integer toInt(Object value) {
        return store.toInt(value);
    }

    public void addOperLog(Long adminId, String module, String operation, String uri, Object requestBody) {
        store.addOperLog(adminId, module, operation, uri, requestBody, true, null);
    }
}
