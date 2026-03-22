package com.yule.admin.mapper.dashboard;

import com.yule.admin.mapper.common.LegacyStoreMapper;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class DashboardMapper {

    private final LegacyStoreMapper store;

    public DashboardMapper(LegacyStoreMapper store) {
        this.store = store;
    }

    public Set<Long> resolveCampusScope(boolean superAdmin, Long sessionSchoolId, Long querySchoolId) {
        if (!superAdmin) {
            if (sessionSchoolId == null) {
                return Set.of();
            }
            return Set.copyOf(store.campusIdsBySchoolId(sessionSchoolId));
        }
        if (querySchoolId == null) {
            return Set.copyOf(store.listCampuses().stream().map(item -> store.toLong(item.get("id"))).toList());
        }
        Map<String, Object> school = store.schoolById(querySchoolId);
        if (school == null) {
            return Set.of();
        }
        return Set.copyOf(store.campusIdsBySchoolId(querySchoolId));
    }

    public List<Map<String, Object>> listOrders() {
        return store.listOrders();
    }

    public List<Map<String, Object>> listRunners() {
        return store.listRunners();
    }

    public List<Map<String, Object>> listRunnerApplies() {
        return store.listRunnerApplies();
    }

    public List<Map<String, Object>> listComplaints() {
        return store.listComplaints();
    }

    public List<Map<String, Object>> listPayments() {
        return store.listPayments();
    }

    public List<Map<String, Object>> listUsers() {
        return store.listUsers();
    }

    public List<Map<String, Object>> listServiceTypes() {
        return store.listServiceTypes();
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

    public java.time.LocalDateTime toLocalDateTime(Object value) {
        return store.toLocalDateTime(value);
    }
}
