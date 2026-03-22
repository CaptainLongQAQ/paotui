package com.yule.admin.mapper.common;

import com.yule.admin.store.InMemoryDataStore;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Component;

@Component
public class LegacyStoreMapper {

    private final InMemoryDataStore store;

    public LegacyStoreMapper(InMemoryDataStore store) {
        this.store = store;
    }

    public List<Map<String, Object>> listTable(String tableName) {
        return store.listTable(tableName);
    }

    public List<Map<String, Object>> listAdmins() {
        return store.listAdmins();
    }

    public List<Map<String, Object>> listRoles() {
        return store.listRoles();
    }

    public List<Map<String, Object>> listMenus() {
        return store.listMenus();
    }

    public List<Map<String, Object>> listAdminRoles() {
        return store.listAdminRoles();
    }

    public List<Map<String, Object>> listRoleMenus() {
        return store.listRoleMenus();
    }

    public List<Map<String, Object>> listLoginLogs() {
        return store.listLoginLogs();
    }

    public List<Map<String, Object>> listOperLogs() {
        return store.listOperLogs();
    }

    public List<Map<String, Object>> listUsers() {
        return store.listUsers();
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

    public List<Map<String, Object>> listPayments() {
        return store.listPayments();
    }

    public List<Map<String, Object>> listRefunds() {
        return store.listRefunds();
    }

    public List<Map<String, Object>> listWithdraws() {
        return store.listWithdraws();
    }

    public List<Map<String, Object>> listRunnerIncomes() {
        return store.listRunnerIncomes();
    }

    public List<Map<String, Object>> listRunnerAccounts() {
        return store.listRunnerAccounts();
    }

    public List<Map<String, Object>> listRunnerPunishments() {
        return store.listRunnerPunishments();
    }

    public List<Map<String, Object>> listComplaints() {
        return store.listComplaints();
    }

    public List<Map<String, Object>> listComplaintLogs() {
        return store.listComplaintLogs();
    }

    public List<Map<String, Object>> listOrderLogs() {
        return store.listOrderLogs();
    }

    public List<Map<String, Object>> listUserRealnames() {
        return store.listUserRealnames();
    }

    public List<Map<String, Object>> listUserAddresses() {
        return store.listUserAddresses();
    }

    public List<Map<String, Object>> listServiceTypes() {
        return store.listServiceTypes();
    }

    public List<Map<String, Object>> listSchools() {
        return store.listSchools();
    }

    public List<Map<String, Object>> listCampuses() {
        return store.listCampuses();
    }

    public List<Map<String, Object>> listAreas() {
        return store.listAreas();
    }

    public List<Map<String, Object>> listBuildings() {
        return store.listBuildings();
    }

    public List<Map<String, Object>> listPricingRules() {
        return store.listPricingRules();
    }

    public List<Map<String, Object>> listNotices() {
        return store.listNotices();
    }

    public List<Map<String, Object>> listBanners() {
        return store.listBanners();
    }

    public List<Map<String, Object>> listCouponTemplates() {
        return store.listCouponTemplates();
    }

    public List<Map<String, Object>> listUserCoupons() {
        return store.listUserCoupons();
    }

    public List<Map<String, Object>> listCouponIssueLogs() {
        return store.listCouponIssueLogs();
    }

    public List<Map<String, Object>> listLotteryActivities() {
        return store.listLotteryActivities();
    }

    public List<Map<String, Object>> listLotteryPrizes() {
        return store.listLotteryPrizes();
    }

    public List<Map<String, Object>> listLotteryDrawRecords() {
        return store.listLotteryDrawRecords();
    }

    public List<Map<String, Object>> listLotteryWinRecords() {
        return store.listLotteryWinRecords();
    }

    public List<Map<String, Object>> listPointAccounts() {
        return store.listPointAccounts();
    }

    public List<Map<String, Object>> listPointLedgers() {
        return store.listPointLedgers();
    }

    public List<Map<String, Object>> listPointSignInRecords() {
        return store.listPointSignInRecords();
    }

    public List<Map<String, Object>> listSystemParams() {
        return store.listSystemParams();
    }

    public List<Map<String, Object>> listMessageTemplates() {
        return store.listMessageTemplates();
    }

    public List<Map<String, Object>> roleListByAdminId(Long adminId) {
        List<Long> roleIds = listAdminRoles().stream()
            .filter(item -> Objects.equals(toLong(item.get("adminId")), adminId))
            .map(item -> toLong(item.get("roleId")))
            .filter(Objects::nonNull)
            .toList();
        return listRoles().stream()
            .filter(item -> roleIds.contains(toLong(item.get("id"))))
            .toList();
    }

    public List<String> roleCodesByAdminId(Long adminId) {
        return roleListByAdminId(adminId).stream()
            .map(item -> String.valueOf(item.get("roleCode")))
            .toList();
    }

    public List<Map<String, Object>> menuListByAdminId(Long adminId) {
        List<Long> roleIds = listAdminRoles().stream()
            .filter(item -> Objects.equals(toLong(item.get("adminId")), adminId))
            .map(item -> toLong(item.get("roleId")))
            .filter(Objects::nonNull)
            .toList();
        List<Long> menuIds = listRoleMenus().stream()
            .filter(item -> roleIds.contains(toLong(item.get("roleId"))))
            .map(item -> toLong(item.get("menuId")))
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        return listMenus().stream()
            .filter(item -> menuIds.contains(toLong(item.get("id"))))
            .filter(item -> toInt(item.get("status")) == 1)
            .sorted((left, right) -> Integer.compare(toInt(left.get("sortNo")), toInt(right.get("sortNo"))))
            .toList();
    }

    public List<Long> campusIdsBySchoolId(Long schoolId) {
        return listCampuses().stream()
            .filter(item -> schoolId == null || Objects.equals(toLong(item.get("schoolId")), schoolId))
            .map(item -> toLong(item.get("id")))
            .filter(Objects::nonNull)
            .toList();
    }

    public Map<String, Object> schoolById(Long schoolId) {
        if (schoolId == null) {
            return null;
        }
        return listSchools().stream()
            .filter(item -> Objects.equals(toLong(item.get("id")), schoolId))
            .findFirst()
            .orElse(null);
    }

    public Long schoolIdByCampusId(Long campusId) {
        if (campusId == null) {
            return null;
        }
        return listCampuses().stream()
            .filter(item -> Objects.equals(toLong(item.get("id")), campusId))
            .map(item -> toLong(item.get("schoolId")))
            .findFirst()
            .orElse(null);
    }

    public boolean campusBelongsSchool(Long campusId, Long schoolId) {
        if (campusId == null || schoolId == null) {
            return false;
        }
        return Objects.equals(schoolIdByCampusId(campusId), schoolId);
    }

    public Map<String, Object> getById(String tableName, Long id, String label) {
        return store.getById(tableName, id, label);
    }

    public Map<String, Object> insertRecord(String tableName, Map<String, Object> data) {
        return store.insertRecord(tableName, data);
    }

    public void updateRecord(String tableName, Long id, Map<String, Object> data) {
        store.updateRecord(tableName, id, data);
    }

    public void deleteRecord(String tableName, Long id) {
        store.deleteRecord(tableName, id);
    }

    public Map<String, Object> cloneRecord(Map<String, Object> source) {
        return store.cloneRecord(source);
    }

    public Map<String, Object> enrichOrder(Map<String, Object> source) {
        Map<String, Object> result = cloneRecord(source);
        Map<String, Object> user = listUsers().stream()
            .filter(item -> Objects.equals(toLong(item.get("id")), toLong(source.get("userId"))))
            .findFirst()
            .orElse(null);
        if (user != null) {
            result.put("userNickname", user.get("nickname"));
            result.put("userPhone", user.get("phone"));
        }
        Map<String, Object> serviceType = listServiceTypes().stream()
            .filter(item -> Objects.equals(toLong(item.get("id")), toLong(source.get("serviceTypeId"))))
            .findFirst()
            .orElse(null);
        if (serviceType != null) {
            result.put("serviceName", serviceType.get("serviceName"));
            result.put("serviceCode", serviceType.get("serviceCode"));
        }
        if (source.get("runnerId") != null) {
            Map<String, Object> runner = listRunners().stream()
                .filter(item -> Objects.equals(toLong(item.get("id")), toLong(source.get("runnerId"))))
                .findFirst()
                .orElse(null);
            if (runner != null) {
                result.put("runnerNo", runner.get("runnerNo"));
                Map<String, Object> runnerUser = listUsers().stream()
                    .filter(item -> Objects.equals(toLong(item.get("id")), toLong(runner.get("userId"))))
                    .findFirst()
                    .orElse(null);
                if (runnerUser != null) {
                    result.put("runnerName", runnerUser.get("nickname"));
                    result.put("runnerPhone", runnerUser.get("phone"));
                }
            }
        }
        result.put("extension", queryOrderExtension(source));
        return result;
    }

    public Map<String, Object> queryOrderExtension(Map<String, Object> order) {
        Long orderId = toLong(order.get("id"));
        String bizType = String.valueOf(order.get("bizType"));
        String tableName = switch (bizType) {
            case "express" -> "ord_order_express";
            case "takeout" -> "ord_order_takeout";
            case "buy" -> "ord_order_buy";
            case "delivery" -> "ord_order_delivery";
            case "custom" -> "ord_order_custom";
            default -> null;
        };
        if (tableName == null) {
            return null;
        }
        return listTable(tableName).stream()
            .filter(item -> Objects.equals(toLong(item.get("orderId")), orderId))
            .findFirst()
            .orElse(null);
    }

    public List<Map<String, Object>> orderLogsByOrderId(Long orderId) {
        return listOrderLogs().stream()
            .filter(item -> Objects.equals(toLong(item.get("orderId")), orderId))
            .sorted((left, right) -> compareTime(left.get("createdTime"), right.get("createdTime")))
            .toList();
    }

    public List<Map<String, Object>> complaintLogsByComplaintId(Long complaintId) {
        return listComplaintLogs().stream()
            .filter(item -> Objects.equals(toLong(item.get("complaintId")), complaintId))
            .sorted((left, right) -> compareTime(left.get("createdTime"), right.get("createdTime")))
            .toList();
    }

    public Map<String, Object> record(Object... kvPairs) {
        return store.record(kvPairs);
    }

    public String nextCode(String prefix) {
        return store.nextCode(prefix);
    }

    public void addLoginLog(Long adminId, String username, boolean success, String failReason) {
        store.addLoginLog(adminId, username, success, failReason);
    }

    public void addOperLog(Long adminId, String module, String operation, String uri, Object body) {
        store.addOperLog(adminId, module, operation, uri, body, true, null);
    }

    public void addOperLog(Long adminId, String module, String operation, String uri, Object body, boolean success, String errorMsg) {
        store.addOperLog(adminId, module, operation, uri, body, success, errorMsg);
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

    public Double toDouble(Object value) {
        return store.toDouble(value);
    }

    public LocalDateTime toLocalDateTime(Object value) {
        return store.toLocalDateTime(value);
    }

    private int compareTime(Object left, Object right) {
        LocalDateTime leftTime = toLocalDateTime(left);
        LocalDateTime rightTime = toLocalDateTime(right);
        if (leftTime == null || rightTime == null) {
            return 0;
        }
        return leftTime.compareTo(rightTime);
    }
}
