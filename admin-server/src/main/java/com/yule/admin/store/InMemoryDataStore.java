package com.yule.admin.store;

import com.yule.admin.common.BizException;
import com.yule.admin.mapper.support.TableMapperRegistry;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Service;

@Service
public class InMemoryDataStore {

    public final List<Map<String, Object>> runnerPunishments = Collections.synchronizedList(new ArrayList<>());
    public final List<Map<String, Object>> messageTemplates = Collections.synchronizedList(new ArrayList<>());
    public final Map<String, String> systemParams = new ConcurrentHashMap<>();

    private final TableMapperRegistry tableMapperRegistry;
    private final AtomicLong codeSequence = new AtomicLong(System.currentTimeMillis());

    public InMemoryDataStore(TableMapperRegistry tableMapperRegistry) {
        this.tableMapperRegistry = tableMapperRegistry;
        initLocalConfigs();
    }

    public List<Map<String, Object>> listAdmins() { return listTable("sys_admin"); }
    public List<Map<String, Object>> listRoles() { return listTable("sys_role"); }
    public List<Map<String, Object>> listMenus() { return listTable("sys_menu"); }
    public List<Map<String, Object>> listAdminRoles() { return listTable("sys_admin_role"); }
    public List<Map<String, Object>> listRoleMenus() { return listTable("sys_role_menu"); }
    public List<Map<String, Object>> listLoginLogs() { return listTable("sys_login_log"); }
    public List<Map<String, Object>> listOperLogs() { return listTable("sys_oper_log"); }
    public List<Map<String, Object>> listSchools() { return listTable("base_school"); }
    public List<Map<String, Object>> listCampuses() { return listTable("base_campus"); }
    public List<Map<String, Object>> listAreas() { return listTable("base_area"); }
    public List<Map<String, Object>> listBuildings() { return listTable("base_building"); }
    public List<Map<String, Object>> listServiceTypes() { return listTable("base_service_type"); }
    public List<Map<String, Object>> listPricingRules() { return listTable("base_pricing_rule"); }
    public List<Map<String, Object>> listUsers() { return listTable("usr_user"); }
    public List<Map<String, Object>> listUserRealnames() { return listTable("usr_user_realname"); }
    public List<Map<String, Object>> listUserAddresses() { return listTable("usr_user_address"); }
    public List<Map<String, Object>> listRunnerApplies() { return listTable("usr_runner_apply"); }
    public List<Map<String, Object>> listRunners() { return listTable("usr_runner_profile"); }
    public List<Map<String, Object>> listRunnerAccounts() { return listTable("usr_runner_account"); }
    public List<Map<String, Object>> listRunnerIncomes() { return listTable("usr_runner_income"); }
    public List<Map<String, Object>> listWithdraws() { return listTable("usr_runner_withdraw"); }
    public List<Map<String, Object>> listOrders() { return listTable("ord_order"); }
    public List<Map<String, Object>> listOrderLogs() { return listTable("ord_order_log"); }
    public List<Map<String, Object>> listOrderAssigns() { return listTable("ord_order_assign"); }
    public List<Map<String, Object>> listComplaints() { return listTable("afs_complaint"); }
    public List<Map<String, Object>> listComplaintLogs() { return listTable("afs_complaint_log"); }
    public List<Map<String, Object>> listPayments() { return listTable("pay_payment"); }
    public List<Map<String, Object>> listRefunds() { return listTable("pay_refund"); }
    public List<Map<String, Object>> listNotices() { return listTable("mkt_notice"); }
    public List<Map<String, Object>> listBanners() { return listTable("mkt_banner"); }
    public List<Map<String, Object>> listCouponTemplates() { return listTable("mkt_coupon_template"); }
    public List<Map<String, Object>> listUserCoupons() { return listTable("mkt_user_coupon"); }
    public List<Map<String, Object>> listCouponIssueLogs() { return listTable("mkt_coupon_issue_log"); }
    public List<Map<String, Object>> listPointAccounts() { return listTable("mkt_point_account"); }
    public List<Map<String, Object>> listPointLedgers() { return listTable("mkt_point_ledger"); }
    public List<Map<String, Object>> listPointSignInRecords() { return listTable("mkt_point_sign_in_record"); }
    public List<Map<String, Object>> listLotteryActivities() { return listTable("mkt_lottery_activity"); }
    public List<Map<String, Object>> listLotteryPrizes() { return listTable("mkt_lottery_prize"); }
    public List<Map<String, Object>> listLotteryDrawRecords() { return listTable("mkt_lottery_draw_record"); }
    public List<Map<String, Object>> listLotteryWinRecords() { return listTable("mkt_lottery_win_record"); }
    public List<Map<String, Object>> listRunnerPunishments() { return listTable("usr_runner_punish"); }
    public List<Map<String, Object>> listSystemParams() { return listTable("sys_param"); }
    public List<Map<String, Object>> listMessageTemplates() { return listTable("sys_message_template"); }

    public List<Map<String, Object>> listTable(String table) {
        return tableMapperRegistry.getMapper(table).selectAll().stream().map(this::toCamelMap).toList();
    }

    public long countTable(String table) {
        return tableMapperRegistry.getMapper(table).countAll();
    }

    public Map<String, Object> insertRecord(String table, Map<String, Object> data) {
        Map<String, Object> dbData = toSnakeMap(data);
        tableMapperRegistry.getMapper(table).insert(dbData);
        Object generatedId = dbData.get("id");
        Map<String, Object> result = new LinkedHashMap<>(data);
        if (generatedId != null) {
            result.put("id", toLong(generatedId));
        }
        return result;
    }

    public void updateRecord(String table, Long id, Map<String, Object> data) {
        Map<String, Object> dbData = toSnakeMap(data);
        tableMapperRegistry.getMapper(table).updateById(id, dbData);
    }

    public void deleteRecord(String table, Long id) {
        tableMapperRegistry.getMapper(table).deleteById(id);
    }

    public Map<String, Object> getById(String table, Long id, String label) {
        Map<String, Object> data = tableMapperRegistry.getMapper(table).selectById(id);
        if (data == null || data.isEmpty()) {
            throw new BizException(label + "不存在");
        }
        return toCamelMap(data);
    }

    public Map<String, Object> requireById(List<Map<String, Object>> list, Long id, String label) {
        return list.stream()
            .filter(item -> Objects.equals(toLong(item.get("id")), id))
            .findFirst()
            .orElseThrow(() -> new BizException(label + "不存在"));
    }

    public boolean containsText(Object value, String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return true;
        }
        return value != null && String.valueOf(value).toLowerCase().contains(keyword.toLowerCase());
    }

    public Map<String, Object> cloneRecord(Map<String, Object> source) {
        return new LinkedHashMap<>(source);
    }

    public Map<String, Object> record(Object... values) {
        LinkedHashMap<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i < values.length; i += 2) {
            map.put(String.valueOf(values[i]), values[i + 1]);
        }
        return map;
    }

    public String nextCode(String prefix) {
        return prefix + codeSequence.getAndIncrement();
    }

    public LocalDateTime now() {
        return LocalDateTime.now();
    }

    public Long toLong(Object value) {
        if (value == null) return null;
        if (value instanceof Number number) return number.longValue();
        return Long.parseLong(String.valueOf(value));
    }

    public Integer toInt(Object value) {
        if (value == null) return null;
        if (value instanceof Number number) return number.intValue();
        return Integer.parseInt(String.valueOf(value));
    }

    public Double toDouble(Object value) {
        if (value == null) return 0D;
        if (value instanceof Number number) return number.doubleValue();
        return Double.parseDouble(String.valueOf(value));
    }

    public LocalDateTime toLocalDateTime(Object value) {
        if (value == null) return null;
        if (value instanceof LocalDateTime time) return time;
        if (value instanceof Timestamp timestamp) return timestamp.toLocalDateTime();
        if (value instanceof java.util.Date date) return LocalDateTime.ofInstant(date.toInstant(), ZoneId.systemDefault());
        return LocalDateTime.parse(String.valueOf(value).replace(" ", "T"));
    }

    public void addLoginLog(Long adminId, String username, boolean success, String failReason) {
        insertRecord("sys_login_log", record(
            "adminId", adminId,
            "username", username,
            "loginIp", "127.0.0.1",
            "loginLocation", "本地开发环境",
            "userAgent", "Codex CLI",
            "loginResult", success ? 1 : 0,
            "failReason", failReason,
            "createdTime", now()
        ));
    }

    public void addOperLog(Long adminId, String moduleName, String bizType, String requestUri, Object requestParam, boolean success, String errorMsg) {
        insertRecord("sys_oper_log", record(
            "adminId", adminId,
            "moduleName", moduleName,
            "bizType", bizType,
            "requestMethod", "POST",
            "requestUri", requestUri,
            "requestParam", requestParam == null ? null : String.valueOf(requestParam),
            "responseData", null,
            "operIp", "127.0.0.1",
            "operResult", success ? 1 : 0,
            "errorMsg", errorMsg,
            "createdTime", now()
        ));
    }

    public List<Map<String, Object>> roleListByAdminId(Long adminId) {
        List<Long> roleIds = listAdminRoles().stream()
            .filter(item -> Objects.equals(toLong(item.get("adminId")), adminId))
            .map(item -> toLong(item.get("roleId")))
            .toList();
        return listRoles().stream().filter(item -> roleIds.contains(toLong(item.get("id")))).toList();
    }

    public List<String> roleCodesByAdminId(Long adminId) {
        return roleListByAdminId(adminId).stream().map(item -> String.valueOf(item.get("roleCode"))).toList();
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

    public List<Long> campusIdsBySchoolId(Long schoolId) {
        return listCampuses().stream()
            .filter(item -> schoolId == null || Objects.equals(toLong(item.get("schoolId")), schoolId))
            .map(item -> toLong(item.get("id")))
            .toList();
    }

    public boolean campusBelongsSchool(Long campusId, Long schoolId) {
        if (campusId == null || schoolId == null) {
            return false;
        }
        return Objects.equals(schoolIdByCampusId(campusId), schoolId);
    }

    public List<Map<String, Object>> menuListByAdminId(Long adminId) {
        List<Long> roleIds = listAdminRoles().stream()
            .filter(item -> Objects.equals(toLong(item.get("adminId")), adminId))
            .map(item -> toLong(item.get("roleId")))
            .toList();
        List<Long> menuIds = listRoleMenus().stream()
            .filter(item -> roleIds.contains(toLong(item.get("roleId"))))
            .map(item -> toLong(item.get("menuId")))
            .distinct()
            .toList();
        return listMenus().stream()
            .filter(item -> menuIds.contains(toLong(item.get("id"))) && toInt(item.get("status")) == 1)
            .sorted((a, b) -> Integer.compare(toInt(a.get("sortNo")), toInt(b.get("sortNo"))))
            .toList();
    }

    public List<Map<String, Object>> orderLogsByOrderId(Long orderId) {
        return listOrderLogs().stream()
            .filter(item -> Objects.equals(toLong(item.get("orderId")), orderId))
            .sorted((a, b) -> {
                LocalDateTime left = toLocalDateTime(a.get("createdTime"));
                LocalDateTime right = toLocalDateTime(b.get("createdTime"));
                if (left == null || right == null) {
                    return 0;
                }
                return left.compareTo(right);
            })
            .toList();
    }

    public List<Map<String, Object>> complaintLogsByComplaintId(Long complaintId) {
        return listComplaintLogs().stream()
            .filter(item -> Objects.equals(toLong(item.get("complaintId")), complaintId))
            .sorted((a, b) -> {
                LocalDateTime left = toLocalDateTime(a.get("createdTime"));
                LocalDateTime right = toLocalDateTime(b.get("createdTime"));
                if (left == null || right == null) {
                    return 0;
                }
                return left.compareTo(right);
            })
            .toList();
    }

    public Map<String, Object> enrichOrder(Map<String, Object> order) {
        Map<String, Object> result = cloneRecord(order);
        Map<String, Object> user = listUsers().stream().filter(item -> Objects.equals(toLong(item.get("id")), toLong(order.get("userId")))).findFirst().orElse(null);
        if (user != null) {
            result.put("userNickname", user.get("nickname"));
            result.put("userPhone", user.get("phone"));
        }
        Map<String, Object> serviceType = listServiceTypes().stream()
            .filter(item -> Objects.equals(toLong(item.get("id")), toLong(order.get("serviceTypeId"))))
            .findFirst()
            .orElse(null);
        if (serviceType != null) {
            result.put("serviceName", serviceType.get("serviceName"));
            result.put("serviceCode", serviceType.get("serviceCode"));
        }
        if (order.get("runnerId") != null) {
            Map<String, Object> runner = listRunners().stream().filter(item -> Objects.equals(toLong(item.get("id")), toLong(order.get("runnerId")))).findFirst().orElse(null);
            if (runner != null) {
                result.put("runnerNo", runner.get("runnerNo"));
                Map<String, Object> runnerUser = listUsers().stream().filter(item -> Objects.equals(toLong(item.get("id")), toLong(runner.get("userId")))).findFirst().orElse(null);
                if (runnerUser != null) {
                    result.put("runnerName", runnerUser.get("nickname"));
                    result.put("runnerPhone", runnerUser.get("phone"));
                }
            }
        }
        result.put("extension", queryOrderExtension(order));
        return result;
    }

    public Map<String, Object> queryOrderExtension(Map<String, Object> order) {
        Long orderId = toLong(order.get("id"));
        String bizType = String.valueOf(order.get("bizType"));
        String table = switch (bizType) {
            case "express" -> "ord_order_express";
            case "takeout" -> "ord_order_takeout";
            case "buy" -> "ord_order_buy";
            case "delivery" -> "ord_order_delivery";
            case "custom" -> "ord_order_custom";
            default -> null;
        };
        if (table == null) {
            return null;
        }
        return listTable(table).stream().filter(item -> Objects.equals(toLong(item.get("orderId")), orderId)).findFirst().orElse(null);
    }

    public long todayOrderCount() {
        LocalDate today = LocalDate.now();
        return listOrders().stream().filter(item -> {
            LocalDateTime time = toLocalDateTime(item.get("createdTime"));
            return time != null && time.toLocalDate().equals(today);
        }).count();
    }

    public double todayRevenue() {
        LocalDate today = LocalDate.now();
        return listPayments().stream()
            .filter(item -> toInt(item.get("payStatus")) == 1)
            .filter(item -> {
                LocalDateTime time = toLocalDateTime(item.get("createdTime"));
                return time != null && time.toLocalDate().equals(today);
            })
            .mapToDouble(item -> toDouble(item.get("payAmount")))
            .sum();
    }

    public void seedDemoDataIfNeeded() {
        seedBaseConfigWithSchool();
        seedSystem();
        seedBizData();
    }

    private void seedSystem() {
        if (countTable("sys_role") == 0) {
            insertRecord("sys_role", record("roleCode", "SUPER_ADMIN", "roleName", "超级管理员", "status", 1, "remark", "系统最高权限角色", "createdTime", now(), "updatedTime", now(), "deleted", 0));
            insertRecord("sys_role", record("roleCode", "OPERATOR", "roleName", "运营管理员", "status", 1, "remark", "负责订单与用户运营", "createdTime", now(), "updatedTime", now(), "deleted", 0));
            insertRecord("sys_role", record("roleCode", "FINANCE", "roleName", "财务管理员", "status", 1, "remark", "负责财务与提现审核", "createdTime", now(), "updatedTime", now(), "deleted", 0));
        }
        if (countTable("sys_menu") == 0) {
            insertRecord("sys_menu", record("parentId", 0L, "menuType", "MENU", "menuName", "工作台", "permissionCode", "dashboard:view", "path", "/dashboard", "component", "DashboardPage", "icon", "DataBoard", "sortNo", 1, "visible", 1, "status", 1, "createdTime", now(), "updatedTime", now(), "deleted", 0));
            insertRecord("sys_menu", record("parentId", 0L, "menuType", "MENU", "menuName", "鐢ㄦ埛绠＄悊", "permissionCode", "user:view", "path", "/users", "component", "UsersPage", "icon", "User", "sortNo", 2, "visible", 1, "status", 1, "createdTime", now(), "updatedTime", now(), "deleted", 0));
            insertRecord("sys_menu", record("parentId", 0L, "menuType", "MENU", "menuName", "跑腿员管理", "permissionCode", "runner:view", "path", "/runners", "component", "RunnersPage", "icon", "Guide", "sortNo", 3, "visible", 1, "status", 1, "createdTime", now(), "updatedTime", now(), "deleted", 0));
            insertRecord("sys_menu", record("parentId", 0L, "menuType", "MENU", "menuName", "璁㈠崟绠＄悊", "permissionCode", "order:view", "path", "/orders", "component", "OrdersPage", "icon", "Tickets", "sortNo", 4, "visible", 1, "status", 1, "createdTime", now(), "updatedTime", now(), "deleted", 0));
            insertRecord("sys_menu", record("parentId", 0L, "menuType", "MENU", "menuName", "鍞悗绠＄悊", "permissionCode", "complaint:view", "path", "/complaints", "component", "ComplaintsPage", "icon", "Warning", "sortNo", 5, "visible", 1, "status", 1, "createdTime", now(), "updatedTime", now(), "deleted", 0));
            insertRecord("sys_menu", record("parentId", 0L, "menuType", "MENU", "menuName", "璐㈠姟缁撶畻", "permissionCode", "finance:view", "path", "/finance", "component", "FinancePage", "icon", "Money", "sortNo", 6, "visible", 1, "status", 1, "createdTime", now(), "updatedTime", now(), "deleted", 0));
            insertRecord("sys_menu", record("parentId", 0L, "menuType", "MENU", "menuName", "鍩虹閰嶇疆", "permissionCode", "config:view", "path", "/config", "component", "ConfigPage", "icon", "Setting", "sortNo", 7, "visible", 1, "status", 1, "createdTime", now(), "updatedTime", now(), "deleted", 0));
            insertRecord("sys_menu", record("parentId", 0L, "menuType", "MENU", "menuName", "钀ラ攢杩愯惀", "permissionCode", "coupon:view", "path", "/coupons", "component", "CouponsPage", "icon", "Present", "sortNo", 8, "visible", 1, "status", 1, "createdTime", now(), "updatedTime", now(), "deleted", 0));
            insertRecord("sys_menu", record("parentId", 0L, "menuType", "MENU", "menuName", "绯荤粺绠＄悊", "permissionCode", "system:view", "path", "/system", "component", "SystemPage", "icon", "Tools", "sortNo", 9, "visible", 1, "status", 1, "createdTime", now(), "updatedTime", now(), "deleted", 0));
        }
        if (countTable("sys_admin") == 0) {
            Long defaultSchoolId = defaultSchoolId();
            Map<String, Object> admin = insertRecord("sys_admin", record("username", "admin", "password", "admin123456", "nickname", "超级管理员", "phone", "13800000000", "email", "admin@yule.com", "schoolId", null, "status", 1, "lastLoginTime", now().minusDays(1), "remark", "系统初始化账号", "createdTime", now(), "updatedTime", now(), "deleted", 0));
            Map<String, Object> operator = insertRecord("sys_admin", record("username", "operator", "password", "operator123", "nickname", "运营管理员", "phone", "13800000001", "email", "operator@yule.com", "schoolId", defaultSchoolId, "status", 1, "lastLoginTime", now().minusHours(10), "remark", "运营账号", "createdTime", now(), "updatedTime", now(), "deleted", 0));
            Map<String, Object> finance = insertRecord("sys_admin", record("username", "finance", "password", "finance123", "nickname", "财务管理员", "phone", "13800000002", "email", "finance@yule.com", "schoolId", defaultSchoolId, "status", 1, "lastLoginTime", now().minusHours(6), "remark", "财务账号", "createdTime", now(), "updatedTime", now(), "deleted", 0));
            Map<String, Object> superRole = listRoles().stream().filter(item -> "SUPER_ADMIN".equals(item.get("roleCode"))).findFirst().orElse(null);
            Map<String, Object> operatorRole = listRoles().stream().filter(item -> "OPERATOR".equals(item.get("roleCode"))).findFirst().orElse(null);
            Map<String, Object> financeRole = listRoles().stream().filter(item -> "FINANCE".equals(item.get("roleCode"))).findFirst().orElse(null);
            insertRecord("sys_admin_role", record("adminId", admin.get("id"), "roleId", superRole == null ? null : superRole.get("id"), "createdTime", now()));
            insertRecord("sys_admin_role", record("adminId", operator.get("id"), "roleId", operatorRole == null ? null : operatorRole.get("id"), "createdTime", now()));
            insertRecord("sys_admin_role", record("adminId", finance.get("id"), "roleId", financeRole == null ? null : financeRole.get("id"), "createdTime", now()));
        }
        if (countTable("sys_role_menu") == 0) {
            Map<String, Object> superRole = listRoles().stream().filter(item -> "SUPER_ADMIN".equals(item.get("roleCode"))).findFirst().orElse(null);
            Map<String, Object> operatorRole = listRoles().stream().filter(item -> "OPERATOR".equals(item.get("roleCode"))).findFirst().orElse(null);
            Map<String, Object> financeRole = listRoles().stream().filter(item -> "FINANCE".equals(item.get("roleCode"))).findFirst().orElse(null);

            List<Map<String, Object>> allMenus = listMenus();
            for (Map<String, Object> menu : allMenus) {
                if (superRole != null) {
                    insertRecord("sys_role_menu", record("roleId", superRole.get("id"), "menuId", menu.get("id"), "createdTime", now()));
                }
                if (operatorRole != null) {
                    insertRecord("sys_role_menu", record("roleId", operatorRole.get("id"), "menuId", menu.get("id"), "createdTime", now()));
                }
                if (financeRole != null) {
                    insertRecord("sys_role_menu", record("roleId", financeRole.get("id"), "menuId", menu.get("id"), "createdTime", now()));
                }
            }
        }
    }

    private void seedBaseConfig() {
        if (countTable("base_school") == 0) {
            insertRecord("base_school", record(
                "schoolCode", "YULE_MAIN",
                "schoolName", "默认校园",
                "status", 1,
                "createdTime", now(),
                "updatedTime", now(),
                "deleted", 0
            ));
        }
        if (countTable("base_campus") == 0) {
            Map<String, Object> campus = insertRecord("base_campus", record("campusCode", "MAIN", "campusName", "主校区", "cityName", "上海", "status", 1, "createdTime", now(), "updatedTime", now(), "deleted", 0));
            insertRecord("base_area", record("campusId", campus.get("id"), "areaCode", "DORM_NORTH", "areaName", "北区宿舍", "areaType", "宿舍区", "sortNo", 1, "status", 1, "createdTime", now(), "updatedTime", now(), "deleted", 0));
            insertRecord("base_area", record("campusId", campus.get("id"), "areaCode", "TEACHING", "areaName", "教学区", "areaType", "教学区", "sortNo", 2, "status", 1, "createdTime", now(), "updatedTime", now(), "deleted", 0));
            insertRecord("base_area", record("campusId", campus.get("id"), "areaCode", "STATION", "areaName", "蹇€掔珯", "areaType", "蹇€掔偣", "sortNo", 3, "status", 1, "createdTime", now(), "updatedTime", now(), "deleted", 0));
            insertRecord("base_area", record("campusId", campus.get("id"), "areaCode", "GATE_EAST", "areaName", "涓滈棬", "areaType", "鏍￠棬", "sortNo", 4, "status", 1, "createdTime", now(), "updatedTime", now(), "deleted", 0));
        }
        if (countTable("base_building") == 0) {
            Map<String, Object> campus = listCampuses().get(0);
            Map<String, Object> dormArea = listAreas().stream().filter(item -> "DORM_NORTH".equals(item.get("areaCode"))).findFirst().orElse(null);
            Map<String, Object> teachingArea = listAreas().stream().filter(item -> "TEACHING".equals(item.get("areaCode"))).findFirst().orElse(null);
            Map<String, Object> stationArea = listAreas().stream().filter(item -> "STATION".equals(item.get("areaCode"))).findFirst().orElse(null);
            Map<String, Object> gateArea = listAreas().stream().filter(item -> "GATE_EAST".equals(item.get("areaCode"))).findFirst().orElse(null);
            insertRecord("base_building", record("campusId", campus.get("id"), "areaId", dormArea == null ? null : dormArea.get("id"), "buildingCode", "D1", "buildingName", "1号宿舍楼", "buildingType", "宿舍楼", "floorCount", 6, "addressDetail", "北区一号楼", "lng", 121.500001, "lat", 31.200001, "status", 1, "createdTime", now(), "updatedTime", now(), "deleted", 0));
            insertRecord("base_building", record("campusId", campus.get("id"), "areaId", dormArea == null ? null : dormArea.get("id"), "buildingCode", "D2", "buildingName", "2号宿舍楼", "buildingType", "宿舍楼", "floorCount", 6, "addressDetail", "北区二号楼", "lng", 121.500011, "lat", 31.200021, "status", 1, "createdTime", now(), "updatedTime", now(), "deleted", 0));
            insertRecord("base_building", record("campusId", campus.get("id"), "areaId", stationArea == null ? null : stationArea.get("id"), "buildingCode", "S1", "buildingName", "鑿滈笩椹跨珯", "buildingType", "椹跨珯", "floorCount", 1, "addressDetail", "鍥句功棣嗘梺", "lng", 121.500101, "lat", 31.200201, "status", 1, "createdTime", now(), "updatedTime", now(), "deleted", 0));
            insertRecord("base_building", record("campusId", campus.get("id"), "areaId", gateArea == null ? null : gateArea.get("id"), "buildingCode", "G1", "buildingName", "东门取餐点", "buildingType", "校门", "floorCount", 1, "addressDetail", "东门快递外卖点", "lng", 121.500301, "lat", 31.200401, "status", 1, "createdTime", now(), "updatedTime", now(), "deleted", 0));
            insertRecord("base_building", record("campusId", campus.get("id"), "areaId", teachingArea == null ? null : teachingArea.get("id"), "buildingCode", "T1", "buildingName", "教学楼A", "buildingType", "教学楼", "floorCount", 8, "addressDetail", "教学区A楼", "lng", 121.500401, "lat", 31.200501, "status", 1, "createdTime", now(), "updatedTime", now(), "deleted", 0));
        }
        if (countTable("base_pricing_rule") == 0 && !listServiceTypes().isEmpty()) {
            Map<String, Object> campus = listCampuses().get(0);
            Map<String, Object> express = listServiceTypes().stream().filter(item -> "EXPRESS".equals(item.get("serviceCode"))).findFirst().orElse(null);
            Map<String, Object> takeout = listServiceTypes().stream().filter(item -> "TAKEOUT".equals(item.get("serviceCode"))).findFirst().orElse(null);
            insertRecord("base_pricing_rule", record("campusId", campus.get("id"), "serviceTypeId", express == null ? null : express.get("id"), "ruleName", "快递代取标准", "baseFee", 3.0, "distanceFeeJson", "[{\"distance\":1000,\"fee\":0}]", "weightFeeJson", "[{\"weight\":5,\"fee\":0}]", "floorFeeJson", "[{\"floor\":3,\"fee\":1}]", "nightFee", 1.0, "peakFee", 1.0, "urgentFee", 2.0, "minAmount", 3.0, "status", 1, "effectiveStartTime", now().minusDays(30), "effectiveEndTime", now().plusYears(1), "createdTime", now(), "updatedTime", now(), "deleted", 0));
            insertRecord("base_pricing_rule", record("campusId", campus.get("id"), "serviceTypeId", takeout == null ? null : takeout.get("id"), "ruleName", "澶栧崠浠ｆ嬁鏍囧噯", "baseFee", 4.0, "distanceFeeJson", "[]", "weightFeeJson", "[]", "floorFeeJson", "[{\"floor\":3,\"fee\":1}]", "nightFee", 1.0, "peakFee", 1.0, "urgentFee", 2.0, "minAmount", 4.0, "status", 1, "effectiveStartTime", now().minusDays(30), "effectiveEndTime", now().plusYears(1), "createdTime", now(), "updatedTime", now(), "deleted", 0));
        }
    }

    private void seedBaseConfigWithSchool() {
        seedBaseConfig();
        Long schoolId = defaultSchoolId();
        if (schoolId == null) {
            return;
        }
        listCampuses().stream()
            .filter(item -> item.get("schoolId") == null)
            .forEach(item -> {
                item.put("schoolId", schoolId);
                item.put("updatedTime", now());
                updateRecord("base_campus", toLong(item.get("id")), item);
            });
    }

    private void seedBizData() {
        if (countTable("usr_user") > 0) {
            return;
        }
        Map<String, Object> campus = listCampuses().get(0);
        Map<String, Object> dormArea = listAreas().stream().filter(item -> "DORM_NORTH".equals(item.get("areaCode"))).findFirst().orElse(null);
        Map<String, Object> dorm1 = listBuildings().stream().filter(item -> "D1".equals(item.get("buildingCode"))).findFirst().orElse(null);
        Map<String, Object> dorm2 = listBuildings().stream().filter(item -> "D2".equals(item.get("buildingCode"))).findFirst().orElse(null);
        Map<String, Object> station = listBuildings().stream().filter(item -> "S1".equals(item.get("buildingCode"))).findFirst().orElse(null);
        Map<String, Object> gate = listBuildings().stream().filter(item -> "G1".equals(item.get("buildingCode"))).findFirst().orElse(null);
        Map<String, Object> express = listServiceTypes().stream().filter(item -> "EXPRESS".equals(item.get("serviceCode"))).findFirst().orElse(null);
        Map<String, Object> takeout = listServiceTypes().stream().filter(item -> "TAKEOUT".equals(item.get("serviceCode"))).findFirst().orElse(null);

        Map<String, Object> user1 = insertRecord("usr_user", record("userNo", "U1001", "nickname", "寮犱笁", "phone", "13900000001", "gender", 1, "campusId", campus.get("id"), "userType", "student", "status", 1, "lastLoginTime", now().minusHours(3), "createdTime", now().minusDays(30), "updatedTime", now(), "deleted", 0));
        Map<String, Object> user2 = insertRecord("usr_user", record("userNo", "U1002", "nickname", "鏉庡洓", "phone", "13900000002", "gender", 2, "campusId", campus.get("id"), "userType", "student", "status", 1, "lastLoginTime", now().minusHours(7), "createdTime", now().minusDays(28), "updatedTime", now(), "deleted", 0));
        Map<String, Object> user3 = insertRecord("usr_user", record("userNo", "U1003", "nickname", "鐜嬩簲", "phone", "13900000003", "gender", 1, "campusId", campus.get("id"), "userType", "student", "status", 0, "lastLoginTime", now().minusDays(2), "createdTime", now().minusDays(26), "updatedTime", now(), "deleted", 0));
        Map<String, Object> user4 = insertRecord("usr_user", record("userNo", "U1004", "nickname", "璧靛叚", "phone", "13900000004", "gender", 1, "campusId", campus.get("id"), "userType", "runner", "status", 1, "lastLoginTime", now().minusHours(5), "createdTime", now().minusDays(20), "updatedTime", now(), "deleted", 0));
        Map<String, Object> user5 = insertRecord("usr_user", record("userNo", "U1005", "nickname", "閽变竷", "phone", "13900000005", "gender", 1, "campusId", campus.get("id"), "userType", "runner", "status", 1, "lastLoginTime", now().minusHours(8), "createdTime", now().minusDays(18), "updatedTime", now(), "deleted", 0));

        insertRecord("usr_user_realname", record("userId", user1.get("id"), "realName", "寮犱笁", "studentNo", "20230001", "verifyStatus", 2, "createdTime", now(), "updatedTime", now(), "deleted", 0));
        insertRecord("usr_user_realname", record("userId", user2.get("id"), "realName", "鏉庡洓", "studentNo", "20230002", "verifyStatus", 2, "createdTime", now(), "updatedTime", now(), "deleted", 0));
        insertRecord("usr_user_realname", record("userId", user4.get("id"), "realName", "璧靛叚", "studentNo", "20220009", "verifyStatus", 2, "createdTime", now(), "updatedTime", now(), "deleted", 0));

        insertRecord("usr_user_address", record("userId", user1.get("id"), "campusId", campus.get("id"), "areaId", dormArea == null ? null : dormArea.get("id"), "buildingId", dorm1 == null ? null : dorm1.get("id"), "roomNo", "305", "contactName", "寮犱笁", "contactPhone", "13900000001", "tagName", "瀹胯垗", "isDefault", 1, "detailAddress", "1鍙峰鑸嶆ゼ305", "createdTime", now(), "updatedTime", now(), "deleted", 0));
        insertRecord("usr_user_address", record("userId", user2.get("id"), "campusId", campus.get("id"), "areaId", dormArea == null ? null : dormArea.get("id"), "buildingId", dorm2 == null ? null : dorm2.get("id"), "roomNo", "612", "contactName", "鏉庡洓", "contactPhone", "13900000002", "tagName", "瀹胯垗", "isDefault", 1, "detailAddress", "2鍙峰鑸嶆ゼ612", "createdTime", now(), "updatedTime", now(), "deleted", 0));

        insertRecord("usr_runner_apply", record("userId", user4.get("id"), "realName", "璧靛叚", "phone", "13900000004", "studentNo", "20220009", "campusId", campus.get("id"), "status", 1, "auditTime", now().minusDays(15), "createdTime", now().minusDays(16), "updatedTime", now().minusDays(15), "deleted", 0));
        insertRecord("usr_runner_apply", record("userId", user5.get("id"), "realName", "閽变竷", "phone", "13900000005", "studentNo", "20220010", "campusId", campus.get("id"), "status", 0, "createdTime", now().minusDays(2), "updatedTime", now().minusDays(2), "deleted", 0));

        Map<String, Object> runner1 = insertRecord("usr_runner_profile", record("userId", user4.get("id"), "runnerNo", "R1001", "campusId", campus.get("id"), "serviceStatus", 1, "authStatus", 1, "creditScore", 98, "totalOrderCount", 36, "totalIncome", 528.50, "goodRatingRate", 98.00, "avgRating", 4.90, "maxProcessingCount", 3, "lastActiveTime", now().minusMinutes(15), "status", 1, "createdTime", now().minusDays(15), "updatedTime", now(), "deleted", 0));
        Map<String, Object> runner2 = insertRecord("usr_runner_profile", record("userId", user5.get("id"), "runnerNo", "R1002", "campusId", campus.get("id"), "serviceStatus", 0, "authStatus", 0, "creditScore", 100, "totalOrderCount", 0, "totalIncome", 0.00, "goodRatingRate", 100.00, "avgRating", 5.00, "maxProcessingCount", 3, "lastActiveTime", now().minusDays(1), "status", 1, "createdTime", now().minusDays(1), "updatedTime", now(), "deleted", 0));
        insertRecord("usr_runner_account", record("runnerId", runner1.get("id"), "availableBalance", 120.50, "frozenBalance", 20.00, "totalIncome", 528.50, "totalWithdraw", 388.00, "status", 1, "createdTime", now(), "updatedTime", now()));
        insertRecord("usr_runner_account", record("runnerId", runner2.get("id"), "availableBalance", 0.00, "frozenBalance", 0.00, "totalIncome", 0.00, "totalWithdraw", 0.00, "status", 1, "createdTime", now(), "updatedTime", now()));

        Map<String, Object> order1 = insertRecord("ord_order", record("orderNo", "ORD20260307001", "userId", user1.get("id"), "runnerId", runner1.get("id"), "campusId", campus.get("id"), "serviceTypeId", express == null ? null : express.get("id"), "bizType", "express", "orderStatus", "IN_PROGRESS", "payStatus", 1, "dispatchMode", "grab", "pickupBuildingId", station == null ? null : station.get("id"), "pickupAddress", "菜鸟驿站", "pickupContactName", "驿站窗口", "pickupContactPhone", "021-0001", "deliveryBuildingId", dorm1 == null ? null : dorm1.get("id"), "deliveryAddress", "1号宿舍楼305", "deliveryContactName", "张三", "deliveryContactPhone", "13900000001", "expectTime", now().plusHours(1), "isUrgent", 1, "remark", "取件码请到场前联系", "goodsCount", 2, "goodsWeight", 1.50, "goodsAmount", 0.00, "baseFee", 3.00, "extraFee", 2.00, "discountAmount", 1.00, "payAmount", 4.00, "runnerIncomeAmount", 3.00, "platformCommissionAmount", 1.00, "acceptTime", now().minusMinutes(50), "pickupTime", now().minusMinutes(20), "autoConfirmTime", now().plusDays(1), "createdTime", now().minusHours(1), "updatedTime", now(), "deleted", 0));
        insertRecord("ord_order_express", record("orderId", order1.get("id"), "courierCompany", "中通", "stationName", "菜鸟驿站", "pickupCode", "A1234", "packageCount", 2, "packageSize", "中件", "isPaidAdvance", 0, "advanceAmount", 0.00, "createdTime", now(), "updatedTime", now()));

        Map<String, Object> order2 = insertRecord("ord_order", record("orderNo", "ORD20260307002", "userId", user2.get("id"), "runnerId", runner1.get("id"), "campusId", campus.get("id"), "serviceTypeId", takeout == null ? null : takeout.get("id"), "bizType", "takeout", "orderStatus", "FINISHED", "payStatus", 1, "dispatchMode", "grab", "pickupBuildingId", gate == null ? null : gate.get("id"), "pickupAddress", "东门取餐点", "pickupContactName", "商家", "pickupContactPhone", "021-1001", "deliveryBuildingId", dorm2 == null ? null : dorm2.get("id"), "deliveryAddress", "2号宿舍楼612", "deliveryContactName", "李四", "deliveryContactPhone", "13900000002", "expectTime", now().minusHours(5), "isUrgent", 0, "remark", "请放宿舍门口", "goodsCount", 1, "goodsWeight", 1.00, "goodsAmount", 18.00, "baseFee", 4.00, "extraFee", 0.00, "discountAmount", 2.00, "payAmount", 20.00, "runnerIncomeAmount", 14.00, "platformCommissionAmount", 6.00, "acceptTime", now().minusHours(6), "pickupTime", now().minusHours(5), "deliveryTime", now().minusHours(4), "finishTime", now().minusHours(4), "autoConfirmTime", now().minusHours(3), "createdTime", now().minusHours(7), "updatedTime", now().minusHours(4), "deleted", 0));
        insertRecord("ord_order_takeout", record("orderId", order2.get("id"), "merchantName", "麦当劳", "pickupPoint", "东门外卖柜", "mealCode", "B7788", "estimatedReadyTime", now().minusHours(6), "isPaid", 1, "createdTime", now(), "updatedTime", now()));

        Map<String, Object> order3 = insertRecord("ord_order", record("orderNo", "ORD20260307003", "userId", user1.get("id"), "campusId", campus.get("id"), "serviceTypeId", express == null ? null : express.get("id"), "bizType", "express", "orderStatus", "WAIT_ACCEPT", "payStatus", 1, "dispatchMode", "grab", "pickupBuildingId", station == null ? null : station.get("id"), "pickupAddress", "鑿滈笩椹跨珯", "pickupContactName", "椹跨珯", "pickupContactPhone", "021-0001", "deliveryBuildingId", dorm1 == null ? null : dorm1.get("id"), "deliveryAddress", "1鍙峰鑸嶆ゼ305", "deliveryContactName", "寮犱笁", "deliveryContactPhone", "13900000001", "expectTime", now().plusHours(2), "isUrgent", 0, "remark", "鍗曚釜鍖呰９", "goodsCount", 1, "goodsWeight", 0.50, "goodsAmount", 0.00, "baseFee", 3.00, "extraFee", 0.00, "discountAmount", 0.00, "payAmount", 3.00, "runnerIncomeAmount", 2.00, "platformCommissionAmount", 1.00, "autoConfirmTime", now().plusDays(1), "createdTime", now().minusMinutes(30), "updatedTime", now().minusMinutes(30), "deleted", 0));
        insertRecord("ord_order_express", record("orderId", order3.get("id"), "courierCompany", "圆通", "stationName", "菜鸟驿站", "pickupCode", "C9988", "packageCount", 1, "packageSize", "小件", "isPaidAdvance", 0, "advanceAmount", 0.00, "createdTime", now(), "updatedTime", now()));

        Map<String, Object> order4 = insertRecord("ord_order", record("orderNo", "ORD20260307004", "userId", user2.get("id"), "runnerId", runner1.get("id"), "campusId", campus.get("id"), "serviceTypeId", express == null ? null : express.get("id"), "bizType", "express", "orderStatus", "AFTER_SALE", "payStatus", 1, "dispatchMode", "assign", "pickupBuildingId", station == null ? null : station.get("id"), "pickupAddress", "菜鸟驿站", "pickupContactName", "驿站", "pickupContactPhone", "021-0001", "deliveryBuildingId", dorm2 == null ? null : dorm2.get("id"), "deliveryAddress", "2号宿舍楼612", "deliveryContactName", "李四", "deliveryContactPhone", "13900000002", "expectTime", now().minusHours(10), "isUrgent", 0, "remark", "已投诉超时", "goodsCount", 1, "goodsWeight", 1.00, "goodsAmount", 0.00, "baseFee", 3.00, "extraFee", 1.00, "discountAmount", 0.00, "payAmount", 4.00, "runnerIncomeAmount", 2.50, "platformCommissionAmount", 1.50, "acceptTime", now().minusHours(12), "pickupTime", now().minusHours(11), "deliveryTime", now().minusHours(9), "finishTime", now().minusHours(9), "autoConfirmTime", now().minusHours(8), "createdTime", now().minusHours(13), "updatedTime", now().minusHours(2), "deleted", 0));
        insertRecord("ord_order_express", record("orderId", order4.get("id"), "courierCompany", "申通", "stationName", "菜鸟驿站", "pickupCode", "D3344", "packageCount", 1, "packageSize", "中件", "isPaidAdvance", 0, "advanceAmount", 0.00, "createdTime", now(), "updatedTime", now()));

        insertRecord("ord_order_log", record("orderId", order1.get("id"), "fromStatus", "WAIT_ACCEPT", "toStatus", "ACCEPTED", "operRole", "runner", "operUserId", runner1.get("id"), "operUserName", "赵六", "remark", "跑腿员接单", "createdTime", now().minusMinutes(50)));
        insertRecord("ord_order_log", record("orderId", order1.get("id"), "fromStatus", "ACCEPTED", "toStatus", "IN_PROGRESS", "operRole", "runner", "operUserId", runner1.get("id"), "operUserName", "赵六", "remark", "已取货", "proofImg", "pickup-proof-1.jpg", "createdTime", now().minusMinutes(20)));
        insertRecord("ord_order_log", record("orderId", order2.get("id"), "fromStatus", "IN_PROGRESS", "toStatus", "FINISHED", "operRole", "system", "operUserId", 0L, "operUserName", "system", "remark", "璁㈠崟瀹屾垚", "proofImg", "delivered-proof-2.jpg", "createdTime", now().minusHours(4)));
        insertRecord("ord_order_log", record("orderId", order4.get("id"), "fromStatus", "FINISHED", "toStatus", "AFTER_SALE", "operRole", "user", "operUserId", user2.get("id"), "operUserName", "鏉庡洓", "remark", "鍙戣捣鎶曡瘔", "createdTime", now().minusHours(2)));
        insertRecord("ord_order_assign", record("orderId", order4.get("id"), "assignType", "人工派单", "runnerId", runner1.get("id"), "assignAdminId", 1L, "assignStatus", 1, "remark", "高峰期人工派单", "createdTime", now().minusHours(12)));

        insertRecord("pay_payment", record("orderId", order1.get("id"), "orderNo", order1.get("orderNo"), "payNo", "PAY20260307001", "payChannel", "wechat", "transactionNo", "WXN0001", "payAmount", 4.0, "payStatus", 1, "payTime", now().minusHours(1), "notifyTime", now().minusHours(1), "createdTime", now().minusHours(1), "updatedTime", now().minusHours(1)));
        insertRecord("pay_payment", record("orderId", order2.get("id"), "orderNo", order2.get("orderNo"), "payNo", "PAY20260307002", "payChannel", "wechat", "transactionNo", "WXN0002", "payAmount", 20.0, "payStatus", 1, "payTime", now().minusHours(7), "notifyTime", now().minusHours(7), "createdTime", now().minusHours(7), "updatedTime", now().minusHours(7)));
        insertRecord("pay_payment", record("orderId", order3.get("id"), "orderNo", order3.get("orderNo"), "payNo", "PAY20260307003", "payChannel", "wechat", "transactionNo", "WXN0003", "payAmount", 3.0, "payStatus", 1, "payTime", now().minusMinutes(30), "notifyTime", now().minusMinutes(30), "createdTime", now().minusMinutes(30), "updatedTime", now().minusMinutes(30)));
        Map<String, Object> payment4 = insertRecord("pay_payment", record("orderId", order4.get("id"), "orderNo", order4.get("orderNo"), "payNo", "PAY20260307004", "payChannel", "wechat", "transactionNo", "WXN0004", "payAmount", 4.0, "payStatus", 1, "payTime", now().minusHours(13), "notifyTime", now().minusHours(13), "createdTime", now().minusHours(13), "updatedTime", now().minusHours(13)));
        insertRecord("usr_runner_income", record("runnerId", runner1.get("id"), "orderId", order2.get("id"), "incomeType", "鏀剁泭", "amount", 14.0, "balanceBefore", 106.5, "balanceAfter", 120.5, "remark", "璁㈠崟瀹屾垚缁撶畻", "createdTime", now().minusHours(2)));
        insertRecord("usr_runner_withdraw", record("runnerId", runner1.get("id"), "withdrawNo", "WD20260307001", "amount", 20.0, "serviceFee", 0.0, "realAmount", 20.0, "accountType", "寰俊", "accountName", "璧靛叚", "accountNo", "wx_zhz", "status", 0, "createdTime", now().minusHours(1), "updatedTime", now().minusHours(1)));

        Map<String, Object> complaint = insertRecord("afs_complaint", record("complaintNo", "CP20260307001", "orderId", order4.get("id"), "userId", user2.get("id"), "runnerId", runner1.get("id"), "complaintType", "超时", "complaintContent", "配送超时且联系不及时", "complaintImg", "[\"complaint-1.jpg\"]", "status", 1, "responsibilityType", "跑腿员", "resultDesc", "处理中，待确认补偿金额", "compensationAmount", 2.0, "refundAmount", 1.0, "handlerAdminId", 2L, "handleTime", now().minusHours(1), "createdTime", now().minusHours(2), "updatedTime", now().minusHours(1)));
        insertRecord("afs_complaint_log", record("complaintId", complaint.get("id"), "operRole", "admin", "operUserId", 2L, "content", "已受理投诉，初步判定跑腿员负主要责任", "createdTime", now().minusHours(1)));
        insertRecord("pay_refund", record("orderId", order4.get("id"), "refundNo", "RF20260307001", "paymentId", payment4.get("id"), "refundAmount", 1.0, "refundReason", "鍞悗琛ュ伩", "refundStatus", 1, "refundChannel", "wechat", "transactionRefundNo", "WXRF0001", "applyUserRole", "admin", "auditAdminId", 2L, "refundTime", now().minusMinutes(40), "createdTime", now().minusMinutes(50), "updatedTime", now().minusMinutes(40)));

        insertRecord("mkt_notice", record("title", "平台公告", "content", "近期晚高峰订单较多，请耐心等待。", "noticeType", "系统", "status", 1, "publishTime", now().minusDays(1), "createdTime", now().minusDays(1), "updatedTime", now().minusDays(1), "deleted", 0));
        insertRecord("mkt_banner", record("title", "鏂颁汉浼樻儬", "imageUrl", "banner-1.jpg", "linkType", "椤甸潰", "linkValue", "/coupon-center", "sortNo", 1, "status", 1, "startTime", now().minusDays(7), "endTime", now().plusDays(7), "createdTime", now().minusDays(7), "updatedTime", now().minusDays(7), "deleted", 0));
        insertRecord("mkt_coupon_template", record("couponName", "鏂扮敤鎴风珛鍑忓埜", "couponType", "鐩村噺", "thresholdAmount", 8.0, "discountAmount", 3.0, "totalCount", 1000, "receivedCount", 120, "usedCount", 73, "validType", "鍥哄畾鏃堕棿", "validStartTime", now().minusDays(7), "validEndTime", now().plusDays(30), "serviceScopeJson", "[\"EXPRESS\",\"TAKEOUT\"]", "status", 1, "createdTime", now().minusDays(7), "updatedTime", now().minusDays(7), "deleted", 0));
    }

    private void initLocalConfigs() {
        if (countTable("sys_message_template") == 0) {
            insertRecord("sys_message_template", record("templateCode", "ORDER_ACCEPTED", "templateName", "鎺ュ崟鎴愬姛閫氱煡", "content", "鎮ㄧ殑璁㈠崟宸茶鎺ュ崟", "status", 1, "createdTime", now(), "updatedTime", now()));
            insertRecord("sys_message_template", record("templateCode", "ORDER_FINISHED", "templateName", "订单完成通知", "content", "您的订单已完成，请及时评价。", "status", 1, "createdTime", now(), "updatedTime", now()));
        }
        if (countTable("sys_param") == 0) {
            insertRecord("sys_param", record("paramKey", "customer.phone", "paramValue", "400-800-2026", "paramName", "瀹㈡湇鐢佃瘽", "remark", "骞冲彴瀹㈡湇鐢佃瘽", "createdTime", now(), "updatedTime", now()));
            insertRecord("sys_param", record("paramKey", "runner.max.processing.count", "paramValue", "3", "paramName", "跑腿员最大进行中订单数", "remark", "接单上限", "createdTime", now(), "updatedTime", now()));
            insertRecord("sys_param", record("paramKey", "order.auto.cancel.minutes", "paramValue", "15", "paramName", "订单自动取消分钟数", "remark", "超时未支付自动取消", "createdTime", now(), "updatedTime", now()));
            insertRecord("sys_param", record("paramKey", "withdraw.min.amount", "paramValue", "10", "paramName", "最低提现金额", "remark", "提现门槛", "createdTime", now(), "updatedTime", now()));
        }
    }

    private Long defaultSchoolId() {
        return listSchools().stream()
            .map(item -> toLong(item.get("id")))
            .findFirst()
            .orElse(null);
    }

    private Map<String, Object> toCamelMap(Map<String, Object> source) {
        LinkedHashMap<String, Object> target = new LinkedHashMap<>();
        source.forEach((key, value) -> target.put(toCamel(String.valueOf(key)), normalizeValue(value)));
        return target;
    }

    private Map<String, Object> toSnakeMap(Map<String, Object> source) {
        LinkedHashMap<String, Object> target = new LinkedHashMap<>();
        source.forEach((key, value) -> target.put(toSnake(String.valueOf(key)), normalizeDbValue(value)));
        return target;
    }

    private Object normalizeValue(Object value) {
        if (value instanceof BigDecimal decimal) {
            return decimal.doubleValue();
        }
        if (value instanceof Timestamp timestamp) {
            return timestamp.toLocalDateTime();
        }
        return value;
    }

    private Object normalizeDbValue(Object value) {
        return value;
    }

    private String toCamel(String value) {
        StringBuilder builder = new StringBuilder();
        boolean upper = false;
        for (char ch : value.toCharArray()) {
            if (ch == '_') {
                upper = true;
                continue;
            }
            builder.append(upper ? Character.toUpperCase(ch) : ch);
            upper = false;
        }
        return builder.toString();
    }

    private String toSnake(String value) {
        StringBuilder builder = new StringBuilder();
        for (char ch : value.toCharArray()) {
            if (Character.isUpperCase(ch)) {
                builder.append('_').append(Character.toLowerCase(ch));
            } else {
                builder.append(ch);
            }
        }
        return builder.toString();
    }
}

