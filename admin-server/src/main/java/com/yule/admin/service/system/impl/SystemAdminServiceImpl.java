package com.yule.admin.service.system.impl;

import com.yule.admin.common.BizException;
import com.yule.admin.common.PageResult;
import com.yule.admin.common.PageUtils;
import com.yule.admin.dto.system.AdminAssignRolesRequestDTO;
import com.yule.admin.dto.system.AdminCreateRequestDTO;
import com.yule.admin.dto.system.AdminUpdateRequestDTO;
import com.yule.admin.dto.system.RoleAssignMenusRequestDTO;
import com.yule.admin.dto.system.RoleCreateRequestDTO;
import com.yule.admin.mapper.system.SystemAdminMapper;
import com.yule.admin.security.AdminSession;
import com.yule.admin.service.system.SystemAdminService;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class SystemAdminServiceImpl implements SystemAdminService {

    private static final String SUPER_ADMIN_ROLE_CODE = "SUPER_ADMIN";

    private final SystemAdminMapper mapper;

    public SystemAdminServiceImpl(SystemAdminMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public PageResult<Map<String, Object>> admins(AdminSession session, int pageNum, int pageSize) {
        List<Map<String, Object>> records = mapper.listAdmins().stream()
            .filter(item -> isSuperAdmin(session) || Objects.equals(mapper.toLong(item.get("schoolId")), session.schoolId()))
            .filter(item -> isSuperAdmin(session) || !isAdminSuperAdmin(mapper.toLong(item.get("id"))))
            .map(item -> {
                Map<String, Object> result = mapper.cloneRecord(item);
                result.put("roles", mapper.roleListByAdminId(mapper.toLong(item.get("id"))));
                result.remove("password");
                Map<String, Object> school = mapper.schoolById(mapper.toLong(item.get("schoolId")));
                result.put("schoolName", school == null ? null : school.get("schoolName"));
                return result;
            })
            .collect(Collectors.toList());
        return PageUtils.page(records, pageNum, pageSize);
    }

    @Override
    public void createAdmin(AdminSession session, AdminCreateRequestDTO body, String uri) {
        List<Long> roleIds = readRoleIds(body.roleIds());
        assertAssignableRoleIds(roleIds, session);
        boolean targetSuperAdmin = containsSuperAdminRole(roleIds);
        validateAdminCredentialForCreate(body.username(), body.password());

        Map<String, Object> admin = new LinkedHashMap<>();
        admin.put("username", body.username());
        admin.put("password", body.password());
        admin.put("nickname", body.nickname());
        admin.put("phone", body.phone());
        admin.put("email", body.email());
        admin.put("remark", body.remark());
        Long schoolId;
        if (isSuperAdmin(session)) {
            schoolId = body.schoolId();
            if (!targetSuperAdmin && schoolId == null) {
                throw new BizException(400, "非超级管理员必须绑定学校");
            }
        } else {
            schoolId = session.schoolId();
        }
        if (schoolId != null && mapper.schoolById(schoolId) == null) {
            throw new BizException(400, "学校不存在");
        }
        if (!targetSuperAdmin && schoolId == null) {
            throw new BizException(400, "非超级管理员必须绑定学校");
        }
        admin.put("schoolId", schoolId);
        admin.put("status", body.status() == null ? 1 : body.status());
        admin.put("createdTime", LocalDateTime.now());
        admin.put("updatedTime", LocalDateTime.now());
        admin.put("deleted", 0);
        Map<String, Object> inserted = mapper.insertRecord("sys_admin", admin);
        for (Long roleId : roleIds) {
            mapper.insertRecord("sys_admin_role", mapper.record(
                "adminId", inserted.get("id"),
                "roleId", roleId,
                "createdTime", LocalDateTime.now()
            ));
        }
        mapper.addOperLog(session.adminId(), "系统管理", "CREATE_ADMIN", uri, body);
    }

    @Override
    public void updateAdmin(AdminSession session, Long id, AdminUpdateRequestDTO body, String uri) {
        Map<String, Object> admin = mapper.getById("sys_admin", id, "管理员");
        assertCanManageAdmin(admin, session, "无权修改该管理员");
        validatePasswordIfProvided(body.password());
        Long targetAdminId = mapper.toLong(admin.get("id"));
        boolean targetSuperAdmin = isAdminSuperAdmin(targetAdminId);

        putIfPresent(admin, "password", body.password());
        putIfPresent(admin, "nickname", body.nickname());
        putIfPresent(admin, "phone", body.phone());
        putIfPresent(admin, "email", body.email());
        putIfPresent(admin, "remark", body.remark());
        if (body.status() != null) {
            admin.put("status", body.status());
        }
        if (isSuperAdmin(session) && body.schoolId() != null) {
            admin.put("schoolId", body.schoolId());
        }
        Long schoolId = mapper.toLong(admin.get("schoolId"));
        if (schoolId != null && mapper.schoolById(schoolId) == null) {
            throw new BizException(400, "学校不存在");
        }
        if (!targetSuperAdmin && schoolId == null) {
            throw new BizException(400, "非超级管理员必须绑定学校");
        }
        admin.put("updatedTime", LocalDateTime.now());
        mapper.updateRecord("sys_admin", id, admin);
        mapper.addOperLog(session.adminId(), "系统管理", "UPDATE_ADMIN", uri, body);
    }

    @Override
    public void assignAdminRoles(AdminSession session, Long id, AdminAssignRolesRequestDTO body, String uri) {
        Map<String, Object> admin = mapper.getById("sys_admin", id, "管理员");
        assertCanManageAdmin(admin, session, "无权修改该管理员角色");

        List<Long> roleIds = readRoleIds(body == null ? null : body.roleIds());
        assertAssignableRoleIds(roleIds, session);
        boolean targetSuperAdmin = containsSuperAdminRole(roleIds);
        if (!targetSuperAdmin && mapper.toLong(admin.get("schoolId")) == null) {
            throw new BizException(400, "非超级管理员必须绑定学校");
        }

        mapper.listAdminRoles().stream()
            .filter(item -> Objects.equals(mapper.toLong(item.get("adminId")), id))
            .forEach(item -> mapper.deleteRecord("sys_admin_role", mapper.toLong(item.get("id"))));
        for (Long roleId : roleIds) {
            mapper.insertRecord("sys_admin_role", mapper.record(
                "adminId", id,
                "roleId", roleId,
                "createdTime", LocalDateTime.now()
            ));
        }
        mapper.addOperLog(session.adminId(), "系统管理", "ASSIGN_ADMIN_ROLES", uri, body);
    }

    @Override
    public List<Map<String, Object>> roles(AdminSession session) {
        List<Map<String, Object>> records = mapper.listRoles().stream()
            .filter(role -> isSuperAdmin(session) || !SUPER_ADMIN_ROLE_CODE.equals(String.valueOf(role.get("roleCode"))))
            .map(mapper::cloneRecord)
            .collect(Collectors.toList());
        for (Map<String, Object> role : records) {
            List<Long> menuIds = mapper.listRoleMenus().stream()
                .filter(item -> Objects.equals(mapper.toLong(item.get("roleId")), mapper.toLong(role.get("id"))))
                .map(item -> mapper.toLong(item.get("menuId")))
                .toList();
            role.put("menuIds", menuIds);
        }
        return records;
    }

    @Override
    public void createRole(AdminSession session, RoleCreateRequestDTO body, String uri) {
        requireSuperAdmin(session);
        String roleCode = body.roleCode() == null ? null : body.roleCode().trim();
        String roleName = body.roleName() == null ? null : body.roleName().trim();
        if (roleCode == null || roleCode.isBlank()) {
            throw new BizException(400, "角色编码不能为空");
        }
        if (roleName == null || roleName.isBlank()) {
            throw new BizException(400, "角色名称不能为空");
        }
        boolean duplicateRoleCode = mapper.listRoles().stream().anyMatch(item ->
            roleCode.equalsIgnoreCase(String.valueOf(item.get("roleCode")))
        );
        if (duplicateRoleCode) {
            throw new BizException(400, "角色编码已存在");
        }
        Map<String, Object> role = new LinkedHashMap<>();
        role.put("roleCode", roleCode);
        role.put("roleName", roleName);
        role.put("remark", body.remark());
        role.put("status", body.status() == null ? 1 : body.status());
        role.put("createdTime", LocalDateTime.now());
        role.put("updatedTime", LocalDateTime.now());
        role.put("deleted", 0);
        mapper.insertRecord("sys_role", role);
        mapper.addOperLog(session.adminId(), "系统管理", "CREATE_ROLE", uri, body);
    }

    @Override
    public void assignMenus(AdminSession session, Long id, RoleAssignMenusRequestDTO body, String uri) {
        requireSuperAdmin(session);
        mapper.getById("sys_role", id, "角色");
        mapper.listRoleMenus().stream()
            .filter(item -> Objects.equals(mapper.toLong(item.get("roleId")), id))
            .forEach(item -> mapper.deleteRecord("sys_role_menu", mapper.toLong(item.get("id"))));
        List<Long> menuIds = body == null ? List.of() : readRoleIds(body.menuIds());
        for (Long menuId : menuIds) {
            mapper.insertRecord("sys_role_menu", mapper.record(
                "roleId", id,
                "menuId", menuId,
                "createdTime", LocalDateTime.now()
            ));
        }
        mapper.addOperLog(session.adminId(), "系统管理", "ASSIGN_ROLE_MENUS", uri, body);
    }

    @Override
    public Map<String, Object> roleMenus(AdminSession session, Long id) {
        if (!isSuperAdmin(session)) {
            throw new BizException(403, "仅超级管理员可执行该操作");
        }
        mapper.getById("sys_role", id, "角色");
        List<Long> menuIds = mapper.listRoleMenus().stream()
            .filter(item -> Objects.equals(mapper.toLong(item.get("roleId")), id))
            .map(item -> mapper.toLong(item.get("menuId")))
            .toList();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("roleId", id);
        data.put("menuIds", menuIds);
        data.put("menus", mapper.listMenus());
        return data;
    }

    @Override
    public List<Map<String, Object>> menus() {
        return mapper.listMenus();
    }

    @Override
    public PageResult<Map<String, Object>> operLogs(int pageNum, int pageSize) {
        List<Map<String, Object>> records = mapper.listOperLogs().stream()
            .sorted((a, b) -> String.valueOf(b.get("createdTime")).compareTo(String.valueOf(a.get("createdTime"))))
            .collect(Collectors.toList());
        return PageUtils.page(records, pageNum, pageSize);
    }

    @Override
    public PageResult<Map<String, Object>> loginLogs(int pageNum, int pageSize) {
        List<Map<String, Object>> records = mapper.listLoginLogs().stream()
            .sorted((a, b) -> String.valueOf(b.get("createdTime")).compareTo(String.valueOf(a.get("createdTime"))))
            .collect(Collectors.toList());
        return PageUtils.page(records, pageNum, pageSize);
    }

    @Override
    public List<Map<String, Object>> params() {
        return mapper.listSystemParams();
    }

    @Override
    public void updateParams(AdminSession session, List<Map<String, Object>> body, String uri) {
        requireSuperAdmin(session);
        for (Map<String, Object> item : body) {
            Long id = mapper.toLong(item.get("id"));
            Map<String, Object> param = mapper.getById("sys_param", id, "系统参数");
            item.forEach((k, v) -> {
                if (!"id".equals(k) && !"createdTime".equals(k)) {
                    param.put(k, v);
                }
            });
            param.put("updatedTime", LocalDateTime.now());
            mapper.updateRecord("sys_param", id, param);
        }
        mapper.addOperLog(session.adminId(), "系统管理", "UPDATE_PARAMS", uri, body);
    }

    @Override
    public List<Map<String, Object>> messageTemplates() {
        return mapper.listMessageTemplates();
    }

    @Override
    public void createMessageTemplate(AdminSession session, Map<String, Object> body, String uri) {
        requireSuperAdmin(session);
        Map<String, Object> template = new LinkedHashMap<>(body);
        template.put("status", body.getOrDefault("status", 1));
        template.put("createdTime", LocalDateTime.now());
        template.put("updatedTime", LocalDateTime.now());
        mapper.insertRecord("sys_message_template", template);
        mapper.addOperLog(session.adminId(), "系统管理", "CREATE_MESSAGE_TEMPLATE", uri, body);
    }

    @Override
    public void updateMessageTemplate(AdminSession session, Long id, Map<String, Object> body, String uri) {
        requireSuperAdmin(session);
        Map<String, Object> template = mapper.getById("sys_message_template", id, "消息模板");
        body.forEach((k, v) -> {
            if (!"id".equals(k) && !"createdTime".equals(k)) {
                template.put(k, v);
            }
        });
        template.put("updatedTime", LocalDateTime.now());
        mapper.updateRecord("sys_message_template", id, template);
        mapper.addOperLog(session.adminId(), "系统管理", "UPDATE_MESSAGE_TEMPLATE", uri, body);
    }

    private void assertCanManageAdmin(Map<String, Object> admin, AdminSession session, String message) {
        Long targetAdminId = mapper.toLong(admin.get("id"));
        if (!isSuperAdmin(session) && isAdminSuperAdmin(targetAdminId)) {
            throw new BizException(403, "仅超级管理员可操作超级管理员账号");
        }
        if (!isSuperAdmin(session) && !Objects.equals(session.schoolId(), mapper.toLong(admin.get("schoolId")))) {
            throw new BizException(403, message);
        }
    }

    private void assertAssignableRoleIds(List<Long> roleIds, AdminSession session) {
        if (isSuperAdmin(session) || roleIds == null || roleIds.isEmpty()) {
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
        return mapper.roleCodesByAdminId(adminId).stream()
            .anyMatch(SUPER_ADMIN_ROLE_CODE::equals);
    }

    private Set<Long> superAdminRoleIds() {
        return mapper.listRoles().stream()
            .filter(item -> SUPER_ADMIN_ROLE_CODE.equals(String.valueOf(item.get("roleCode"))))
            .map(item -> mapper.toLong(item.get("id")))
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

    private void validateAdminCredentialForCreate(String usernameValue, String passwordValue) {
        String username = trimToNull(usernameValue);
        String password = trimToNull(passwordValue);
        if (username == null || username.length() < 6) {
            throw new BizException(400, "管理员账号长度不能少于6位");
        }
        if (password == null || password.length() < 6) {
            throw new BizException(400, "管理员密码长度不能少于6位");
        }
    }

    private void validatePasswordIfProvided(String passwordValue) {
        String password = trimToNull(passwordValue);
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

    private List<Long> readRoleIds(List<Long> roleIds) {
        if (roleIds == null) {
            return List.of();
        }
        return roleIds.stream()
            .filter(Objects::nonNull)
            .distinct()
            .toList();
    }

    private boolean isSuperAdmin(AdminSession session) {
        return session != null && session.superAdmin();
    }

    private void requireSuperAdmin(AdminSession session) {
        if (!isSuperAdmin(session)) {
            throw new BizException(403, "仅超级管理员可执行该操作");
        }
    }

    private void putIfPresent(Map<String, Object> target, String key, Object value) {
        if (value == null) {
            return;
        }
        target.put(key, value);
    }
}

