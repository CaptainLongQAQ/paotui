package com.yule.admin.controller;

import com.yule.admin.common.ApiResponse;
import com.yule.admin.common.PageResult;
import com.yule.admin.common.PageUtils;
import com.yule.admin.store.InMemoryDataStore;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/system")
public class SystemAdminController extends BaseAdminController {

    private final InMemoryDataStore store;

    public SystemAdminController(InMemoryDataStore store) {
        this.store = store;
    }

    @GetMapping("/admins")
    public ApiResponse<PageResult<Map<String, Object>>> admins(HttpServletRequest request,
                                                               @RequestParam(defaultValue = "1") int pageNum,
                                                               @RequestParam(defaultValue = "20") int pageSize) {
        List<Map<String, Object>> records = store.listAdmins().stream()
            .filter(item -> isSuperAdmin(request) || Objects.equals(store.toLong(item.get("schoolId")), currentSchoolId(request)))
            .map(item -> {
                Map<String, Object> result = store.cloneRecord(item);
                result.put("roles", store.roleListByAdminId(store.toLong(item.get("id"))));
                result.remove("password");
                Map<String, Object> school = store.schoolById(store.toLong(item.get("schoolId")));
                result.put("schoolName", school == null ? null : school.get("schoolName"));
                return result;
            })
            .collect(Collectors.toList());
        return ApiResponse.success(PageUtils.page(records, pageNum, pageSize));
    }

    @PostMapping("/admins")
    public ApiResponse<Void> createAdmin(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        Map<String, Object> admin = new LinkedHashMap<>(body);
        Long schoolId = store.toLong(body.get("schoolId"));
        if (isSuperAdmin(request)) {
            admin.put("schoolId", schoolId);
        } else {
            admin.put("schoolId", currentSchoolId(request));
        }
        admin.put("status", body.getOrDefault("status", 1));
        admin.put("createdTime", LocalDateTime.now());
        admin.put("updatedTime", LocalDateTime.now());
        admin.put("deleted", 0);
        Map<String, Object> inserted = store.insertRecord("sys_admin", admin);
        Object roleIdsObj = body.get("roleIds");
        if (roleIdsObj instanceof List<?> roleIds) {
            for (Object roleId : roleIds) {
                store.insertRecord("sys_admin_role", store.record(
                    "adminId", inserted.get("id"),
                    "roleId", Long.parseLong(String.valueOf(roleId)),
                    "createdTime", LocalDateTime.now()
                ));
            }
        }
        store.addOperLog(currentAdminId(request), "系统管理", "CREATE_ADMIN", request.getRequestURI(), body, true, null);
        return ApiResponse.success(null);
    }

    @PutMapping("/admins/{id}")
    public ApiResponse<Void> updateAdmin(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        Map<String, Object> admin = store.getById("sys_admin", id, "管理员");
        if (!isSuperAdmin(request)) {
            requireSchoolScope(request, store.toLong(admin.get("schoolId")), "无权修改其他学校管理员");
        }
        body.forEach((k, v) -> {
            if (!"id".equals(k) && !"createdTime".equals(k) && !"roleIds".equals(k) && !"schoolId".equals(k)) {
                admin.put(k, v);
            }
        });
        if (isSuperAdmin(request) && body.containsKey("schoolId")) {
            admin.put("schoolId", body.get("schoolId"));
        }
        admin.put("updatedTime", LocalDateTime.now());
        store.updateRecord("sys_admin", id, admin);
        store.addOperLog(currentAdminId(request), "系统管理", "UPDATE_ADMIN", request.getRequestURI(), body, true, null);
        return ApiResponse.success(null);
    }

    @PutMapping("/admins/{id}/roles")
    public ApiResponse<Void> assignAdminRoles(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        Map<String, Object> admin = store.getById("sys_admin", id, "管理员");
        if (!isSuperAdmin(request)) {
            requireSchoolScope(request, store.toLong(admin.get("schoolId")), "无权修改其他学校管理员角色");
        }
        store.listAdminRoles().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("adminId")), id))
            .forEach(item -> store.deleteRecord("sys_admin_role", store.toLong(item.get("id"))));
        Object roleIdsObj = body.get("roleIds");
        if (roleIdsObj instanceof List<?> roleIds) {
            for (Object roleId : roleIds) {
                store.insertRecord("sys_admin_role", store.record(
                    "adminId", id,
                    "roleId", Long.parseLong(String.valueOf(roleId)),
                    "createdTime", LocalDateTime.now()
                ));
            }
        }
        store.addOperLog(currentAdminId(request), "系统管理", "ASSIGN_ADMIN_ROLES", request.getRequestURI(), body, true, null);
        return ApiResponse.success(null);
    }

    @GetMapping("/roles")
    public ApiResponse<List<Map<String, Object>>> roles() {
        List<Map<String, Object>> records = store.listRoles().stream().map(store::cloneRecord).collect(Collectors.toList());
        for (Map<String, Object> role : records) {
            List<Long> menuIds = store.listRoleMenus().stream()
                .filter(item -> Objects.equals(store.toLong(item.get("roleId")), store.toLong(role.get("id"))))
                .map(item -> store.toLong(item.get("menuId")))
                .toList();
            role.put("menuIds", menuIds);
        }
        return ApiResponse.success(records);
    }

    @PostMapping("/roles")
    public ApiResponse<Void> createRole(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        Map<String, Object> role = store.cloneRecord(body);
        role.put("status", body.getOrDefault("status", 1));
        role.put("createdTime", LocalDateTime.now());
        role.put("updatedTime", LocalDateTime.now());
        role.put("deleted", 0);
        store.insertRecord("sys_role", role);
        store.addOperLog(currentAdminId(request), "系统管理", "CREATE_ROLE", request.getRequestURI(), body, true, null);
        return ApiResponse.success(null);
    }

    @PutMapping("/roles/{id}/menus")
    public ApiResponse<Void> assignMenus(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        store.getById("sys_role", id, "角色");
        store.listRoleMenus().stream().filter(item -> Objects.equals(store.toLong(item.get("roleId")), id)).forEach(item -> store.deleteRecord("sys_role_menu", store.toLong(item.get("id"))));
        Object menuIdsObj = body.get("menuIds");
        if (menuIdsObj instanceof List<?> menuIds) {
            menuIds.forEach(menuId -> store.insertRecord("sys_role_menu", store.record("roleId", id, "menuId", Long.parseLong(String.valueOf(menuId)), "createdTime", LocalDateTime.now())));
        }
        store.addOperLog(currentAdminId(request), "系统管理", "ASSIGN_ROLE_MENUS", request.getRequestURI(), body, true, null);
        return ApiResponse.success(null);
    }

    @GetMapping("/roles/{id}/menus")
    public ApiResponse<Map<String, Object>> roleMenus(@PathVariable Long id) {
        store.getById("sys_role", id, "角色");
        List<Long> menuIds = store.listRoleMenus().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("roleId")), id))
            .map(item -> store.toLong(item.get("menuId")))
            .toList();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("roleId", id);
        data.put("menuIds", menuIds);
        data.put("menus", store.listMenus());
        return ApiResponse.success(data);
    }

    @GetMapping("/menus/tree")
    public ApiResponse<List<Map<String, Object>>> menus() {
        return ApiResponse.success(store.listMenus());
    }

    @GetMapping("/oper-logs")
    public ApiResponse<PageResult<Map<String, Object>>> operLogs(@RequestParam(defaultValue = "1") int pageNum,
                                                                 @RequestParam(defaultValue = "20") int pageSize) {
        List<Map<String, Object>> records = store.listOperLogs().stream().sorted((a, b) -> String.valueOf(b.get("createdTime")).compareTo(String.valueOf(a.get("createdTime")))).collect(Collectors.toList());
        return ApiResponse.success(PageUtils.page(records, pageNum, pageSize));
    }

    @GetMapping("/login-logs")
    public ApiResponse<PageResult<Map<String, Object>>> loginLogs(@RequestParam(defaultValue = "1") int pageNum,
                                                                  @RequestParam(defaultValue = "20") int pageSize) {
        List<Map<String, Object>> records = store.listLoginLogs().stream().sorted((a, b) -> String.valueOf(b.get("createdTime")).compareTo(String.valueOf(a.get("createdTime")))).collect(Collectors.toList());
        return ApiResponse.success(PageUtils.page(records, pageNum, pageSize));
    }

    @GetMapping("/params")
    public ApiResponse<List<Map<String, Object>>> params() {
        return ApiResponse.success(store.listSystemParams());
    }

    @PutMapping("/params")
    public ApiResponse<Void> updateParams(@RequestBody List<Map<String, Object>> body, HttpServletRequest request) {
        for (Map<String, Object> item : body) {
            Long id = store.toLong(item.get("id"));
            Map<String, Object> param = store.getById("sys_param", id, "系统参数");
            item.forEach((k, v) -> {
                if (!"id".equals(k) && !"createdTime".equals(k)) {
                    param.put(k, v);
                }
            });
            param.put("updatedTime", LocalDateTime.now());
            store.updateRecord("sys_param", id, param);
        }
        store.addOperLog(currentAdminId(request), "系统管理", "UPDATE_PARAMS", request.getRequestURI(), body, true, null);
        return ApiResponse.success(null);
    }

    @GetMapping("/message-templates")
    public ApiResponse<List<Map<String, Object>>> messageTemplates() {
        return ApiResponse.success(store.listMessageTemplates());
    }

    @PostMapping("/message-templates")
    public ApiResponse<Void> createMessageTemplate(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        Map<String, Object> template = new LinkedHashMap<>(body);
        template.put("status", body.getOrDefault("status", 1));
        template.put("createdTime", LocalDateTime.now());
        template.put("updatedTime", LocalDateTime.now());
        store.insertRecord("sys_message_template", template);
        store.addOperLog(currentAdminId(request), "系统管理", "CREATE_MESSAGE_TEMPLATE", request.getRequestURI(), body, true, null);
        return ApiResponse.success(null);
    }

    @PutMapping("/message-templates/{id}")
    public ApiResponse<Void> updateMessageTemplate(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        Map<String, Object> template = store.getById("sys_message_template", id, "消息模板");
        body.forEach((k, v) -> {
            if (!"id".equals(k) && !"createdTime".equals(k)) {
                template.put(k, v);
            }
        });
        template.put("updatedTime", LocalDateTime.now());
        store.updateRecord("sys_message_template", id, template);
        store.addOperLog(currentAdminId(request), "系统管理", "UPDATE_MESSAGE_TEMPLATE", request.getRequestURI(), body, true, null);
        return ApiResponse.success(null);
    }
}
