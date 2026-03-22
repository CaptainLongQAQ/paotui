package com.yule.admin.service.system;

import com.yule.admin.common.PageResult;
import com.yule.admin.dto.system.AdminAssignRolesRequestDTO;
import com.yule.admin.dto.system.AdminCreateRequestDTO;
import com.yule.admin.dto.system.AdminUpdateRequestDTO;
import com.yule.admin.dto.system.RoleAssignMenusRequestDTO;
import com.yule.admin.dto.system.RoleCreateRequestDTO;
import com.yule.admin.security.AdminSession;
import java.util.List;
import java.util.Map;

public interface SystemAdminService {

    PageResult<Map<String, Object>> admins(AdminSession session, int pageNum, int pageSize);

    void createAdmin(AdminSession session, AdminCreateRequestDTO body, String uri);

    void updateAdmin(AdminSession session, Long id, AdminUpdateRequestDTO body, String uri);

    void assignAdminRoles(AdminSession session, Long id, AdminAssignRolesRequestDTO body, String uri);

    List<Map<String, Object>> roles(AdminSession session);

    void createRole(AdminSession session, RoleCreateRequestDTO body, String uri);

    void assignMenus(AdminSession session, Long id, RoleAssignMenusRequestDTO body, String uri);

    Map<String, Object> roleMenus(AdminSession session, Long id);

    List<Map<String, Object>> menus();

    PageResult<Map<String, Object>> operLogs(int pageNum, int pageSize);

    PageResult<Map<String, Object>> loginLogs(int pageNum, int pageSize);

    List<Map<String, Object>> params();

    void updateParams(AdminSession session, List<Map<String, Object>> body, String uri);

    List<Map<String, Object>> messageTemplates();

    void createMessageTemplate(AdminSession session, Map<String, Object> body, String uri);

    void updateMessageTemplate(AdminSession session, Long id, Map<String, Object> body, String uri);
}

