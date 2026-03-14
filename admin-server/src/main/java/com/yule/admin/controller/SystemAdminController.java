package com.yule.admin.controller;

import com.yule.admin.common.ApiResponse;
import com.yule.admin.common.BizException;
import com.yule.admin.common.PageResult;
import com.yule.admin.common.PageUtils;
import com.yule.admin.store.InMemoryDataStore;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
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

    private static final String SUPER_ADMIN_ROLE_CODE = "SUPER_ADMIN";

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
            .filter(item -> isSuperAdmin(request) || !isAdminSuperAdmin(store.toLong(item.get("id"))))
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
        List<Long> roleIds = readRoleIds(body.get("roleIds"));
        assertAssignableRoleIds(roleIds, request);
        boolean targetSuperAdmin = containsSuperAdminRole(roleIds);
        validateAdminCredentialForCreate(body);

        Map<String, Object> admin = new LinkedHashMap<>();
        admin.put("username", body.get("username"));
        admin.put("password", body.get("password"));
        admin.put("nickname", body.get("nickname"));
        admin.put("phone", body.get("phone"));
        admin.put("email", body.get("email"));
        admin.put("remark", body.get("remark"));
        Long schoolId;
        if (isSuperAdmin(request)) {
            schoolId = store.toLong(body.get("schoolId"));
            if (!targetSuperAdmin && schoolId == null) {
                throw new BizException(400, "非超级管理员必须绑定学校");
            }
        } else {
            schoolId = currentSchoolId(request);
        }
        if (schoolId != null && store.schoolById(schoolId) == null) {
            throw new BizException(400, "学校不存在");
        }
        if (!targetSuperAdmin && schoolId == null) {
            throw new BizException(400, "非超级管理员必须绑定学校");
        }
        admin.put("schoolId", schoolId);
        admin.put("status", body.getOrDefault("status", 1));
        admin.put("createdTime", LocalDateTime.now());
        admin.put("updatedTime", LocalDateTime.now());
        admin.put("deleted", 0);
        Map<String, Object> inserted = store.insertRecord("sys_admin", admin);
        for (Long roleId : roleIds) {
            store.insertRecord("sys_admin_role", store.record(
                "adminId", inserted.get("id"),
                "roleId", roleId,
                "createdTime", LocalDateTime.now()
            ));
        }
        store.addOperLog(currentAdminId(request), "系统管理", "CREATE_ADMIN", request.getRequestURI(), body, true, null);
        return ApiResponse.success(null);
    }

    @PutMapping("/admins/{id}")
    public ApiResponse<Void> updateAdmin(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        Map<String, Object> admin = store.getById("sys_admin", id, "管理员");
        assertCanManageAdmin(admin, request, "无权修改该管理员");
        validatePasswordIfProvided(body);
        Long targetAdminId = store.toLong(admin.get("id"));
        boolean targetSuperAdmin = isAdminSuperAdmin(targetAdminId);

        body.forEach((k, v) -> {
            if (!"id".equals(k) && !"createdTime".equals(k) && !"roleIds".equals(k) && !"schoolId".equals(k)) {
                admin.put(k, v);
            }
        });
        if (isSuperAdmin(request) && body.containsKey("schoolId")) {
            admin.put("schoolId", body.get("schoolId"));
        }
        Long schoolId = store.toLong(admin.get("schoolId"));
        if (schoolId != null && store.schoolById(schoolId) == null) {
            throw new BizException(400, "学校不存在");
        }
        if (!targetSuperAdmin && schoolId == null) {
            throw new BizException(400, "非超级管理员必须绑定学校");
        }
        admin.put("updatedTime", LocalDateTime.now());
        store.updateRecord("sys_admin", id, admin);
        store.addOperLog(currentAdminId(request), "系统管理", "UPDATE_ADMIN", request.getRequestURI(), body, true, null);
        return ApiResponse.success(null);
    }

    @PutMapping("/admins/{id}/roles")
    public ApiResponse<Void> assignAdminRoles(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        Map<String, Object> admin = store.getById("sys_admin", id, "管理员");
        assertCanManageAdmin(admin, request, "无权修改该管理员角色");

        List<Long> roleIds = readRoleIds(body.get("roleIds"));
        assertAssignableRoleIds(roleIds, request);
        boolean targetSuperAdmin = containsSuperAdminRole(roleIds);
        if (!targetSuperAdmin && store.toLong(admin.get("schoolId")) == null) {
            throw new BizException(400, "非超级管理员必须绑定学校");
        }

        store.listAdminRoles().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("adminId")), id))
            .forEach(item -> store.deleteRecord("sys_admin_role", store.toLong(item.get("id"))));
        for (Long roleId : roleIds) {
            store.insertRecord("sys_admin_role", store.record(
                "adminId", id,
                "roleId", roleId,
                "createdTime", LocalDateTime.now()
            ));
        }
        store.addOperLog(currentAdminId(request), "系统管理", "ASSIGN_ADMIN_ROLES", request.getRequestURI(), body, true, null);
        return ApiResponse.success(null);
    }

    @GetMapping("/roles")
    public ApiResponse<List<Map<String, Object>>> roles(HttpServletRequest request) {
        List<Map<String, Object>> records = store.listRoles().stream()
            .filter(role -> isSuperAdmin(request) || !SUPER_ADMIN_ROLE_CODE.equals(String.valueOf(role.get("roleCode"))))
            .map(store::cloneRecord)
            .collect(Collectors.toList());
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
        requireSuperAdmin(request);
        String roleCode = body.get("roleCode") == null ? null : String.valueOf(body.get("roleCode")).trim();
        String roleName = body.get("roleName") == null ? null : String.valueOf(body.get("roleName")).trim();
        if (roleCode == null || roleCode.isBlank()) {
            throw new BizException(400, "角色编码不能为空");
        }
        if (roleName == null || roleName.isBlank()) {
            throw new BizException(400, "角色名称不能为空");
        }
        boolean duplicateRoleCode = store.listRoles().stream().anyMatch(item ->
            roleCode.equalsIgnoreCase(String.valueOf(item.get("roleCode")))
        );
        if (duplicateRoleCode) {
            throw new BizException(400, "角色编码已存在");
        }
        Map<String, Object> role = store.cloneRecord(body);
        role.put("roleCode", roleCode);
        role.put("roleName", roleName);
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
        requireSuperAdmin(request);
        store.getById("sys_role", id, "角色");
        store.listRoleMenus().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("roleId")), id))
            .forEach(item -> store.deleteRecord("sys_role_menu", store.toLong(item.get("id"))));
        Object menuIdsObj = body.get("menuIds");
        if (menuIdsObj instanceof List<?> menuIds) {
            menuIds.forEach(menuId -> store.insertRecord("sys_role_menu", store.record(
                "roleId", id,
                "menuId", Long.parseLong(String.valueOf(menuId)),
                "createdTime", LocalDateTime.now()
            )));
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
        List<Map<String, Object>> records = store.listOperLogs().stream()
            .sorted((a, b) -> String.valueOf(b.get("createdTime")).compareTo(String.valueOf(a.get("createdTime"))))
            .collect(Collectors.toList());
        return ApiResponse.success(PageUtils.page(records, pageNum, pageSize));
    }

    @GetMapping("/login-logs")
    public ApiResponse<PageResult<Map<String, Object>>> loginLogs(@RequestParam(defaultValue = "1") int pageNum,
                                                                  @RequestParam(defaultValue = "20") int pageSize) {
        List<Map<String, Object>> records = store.listLoginLogs().stream()
            .sorted((a, b) -> String.valueOf(b.get("createdTime")).compareTo(String.valueOf(a.get("createdTime"))))
            .collect(Collectors.toList());
        return ApiResponse.success(PageUtils.page(records, pageNum, pageSize));
    }

    @GetMapping("/params")
    public ApiResponse<List<Map<String, Object>>> params() {
        return ApiResponse.success(store.listSystemParams());
    }

    @PutMapping("/params")
    public ApiResponse<Void> updateParams(@RequestBody List<Map<String, Object>> body, HttpServletRequest request) {
        requireSuperAdmin(request);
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
        requireSuperAdmin(request);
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
        requireSuperAdmin(request);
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

    private void assertCanManageAdmin(Map<String, Object> admin, HttpServletRequest request, String message) {
        Long targetAdminId = store.toLong(admin.get("id"));
        if (!isSuperAdmin(request) && isAdminSuperAdmin(targetAdminId)) {
            throw new BizException(403, "仅超级管理员可操作超级管理员账号");
        }
        if (!isSuperAdmin(request)) {
            requireSchoolScope(request, store.toLong(admin.get("schoolId")), message);
        }
    }

    private void assertAssignableRoleIds(List<Long> roleIds, HttpServletRequest request) {
        if (isSuperAdmin(request) || roleIds == null || roleIds.isEmpty()) {
            return;
        }
        Set<Long> superRoleIds = superAdminRoleIds();
        boolean containsSuperAdminRole = roleIds.stream().anyMatch(superRoleIds::contains);
        if (containsSuperAdminRole) {
            throw new BizException(403, "仅超级管理员可分配超级管理员角色");
        }
    }

    private boolean isAdminSuperAdmin(Long adminId) {
        if (adminId == null) {
            return false;
        }
        return store.roleCodesByAdminId(adminId).stream()
            .anyMatch(SUPER_ADMIN_ROLE_CODE::equals);
    }

    private Set<Long> superAdminRoleIds() {
        return store.listRoles().stream()
            .filter(item -> SUPER_ADMIN_ROLE_CODE.equals(String.valueOf(item.get("roleCode"))))
            .map(item -> store.toLong(item.get("id")))
            .filter(Objects::nonNull)
            .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private boolean containsSuperAdminRole(List<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            return false;
        }
        Set<Long> superRoleIds = superAdminRoleIds();
        return roleIds.stream().anyMatch(superRoleIds::contains);
    }

    private void validateAdminCredentialForCreate(Map<String, Object> body) {
        String username = trimToNull(body.get("username"));
        String password = trimToNull(body.get("password"));
        if (username == null || username.length() < 6) {
            throw new BizException(400, "管理员账号长度不能少于6位");
        }
        if (password == null || password.length() < 6) {
            throw new BizException(400, "管理员密码长度不能少于6位");
        }
    }

    private void validatePasswordIfProvided(Map<String, Object> body) {
        if (!body.containsKey("password")) {
            return;
        }
        String password = trimToNull(body.get("password"));
        if (password == null) {
            return;
        }
        if (password.length() < 6) {
            throw new BizException(400, "管理员密码长度不能少于6位");
        }
    }

    private String trimToNull(Object value) {
        if (value == null) {
            return null;
        }
        String text = String.valueOf(value).trim();
        return text.isEmpty() ? null : text;
    }

    private List<Long> readRoleIds(Object roleIdsObj) {
        if (!(roleIdsObj instanceof List<?> roleIds)) {
            return List.of();
        }
        return roleIds.stream()
            .map(item -> store.toLong(item))
            .filter(Objects::nonNull)
            .distinct()
            .toList();
    }
}
