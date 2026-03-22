package com.yule.admin.mapper.order;

import com.yule.admin.mapper.common.LegacyStoreMapper;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class AppOrderMapper {

    private final LegacyStoreMapper store;

    public AppOrderMapper(LegacyStoreMapper store) {
        this.store = store;
    }

    public List<Map<String, Object>> listUserAddresses() {
        return store.listUserAddresses();
    }

    public List<Map<String, Object>> listServiceTypes() {
        return store.listServiceTypes();
    }

    public List<Map<String, Object>> listOrders() {
        return store.listOrders();
    }

    public List<Map<String, Object>> listPayments() {
        return store.listPayments();
    }

    public List<Map<String, Object>> listRunnerIncomes() {
        return store.listRunnerIncomes();
    }

    public List<Map<String, Object>> listRunnerAccounts() {
        return store.listRunnerAccounts();
    }

    public List<Map<String, Object>> listComplaints() {
        return store.listComplaints();
    }

    public List<Map<String, Object>> listTable(String tableName) {
        return store.listTable(tableName);
    }

    public List<Map<String, Object>> complaintLogsByComplaintId(Long complaintId) {
        return store.complaintLogsByComplaintId(complaintId);
    }

    public List<Map<String, Object>> orderLogsByOrderId(Long orderId) {
        return store.orderLogsByOrderId(orderId);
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

    public Map<String, Object> record(Object... kvPairs) {
        return store.record(kvPairs);
    }

    public String nextCode(String prefix) {
        return store.nextCode(prefix);
    }

    public Long schoolIdByCampusId(Long campusId) {
        return store.schoolIdByCampusId(campusId);
    }

    public Long toLong(Object value) {
        return store.toLong(value);
    }

    public Integer toInt(Object value) {
        return store.toInt(value);
    }

    public Double toDouble(Object value) {
        return store.toDouble(value);
    }

    public LocalDateTime toLocalDateTime(Object value) {
        return store.toLocalDateTime(value);
    }
}
