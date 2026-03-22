package com.yule.admin.controller;

import com.yule.admin.common.ApiResponse;
import com.yule.admin.common.PageResult;
import com.yule.admin.dto.system.AdminAssignRolesRequestDTO;
import com.yule.admin.dto.system.AdminCreateRequestDTO;
import com.yule.admin.dto.system.AdminUpdateRequestDTO;
import com.yule.admin.dto.system.RoleAssignMenusRequestDTO;
import com.yule.admin.dto.system.RoleCreateRequestDTO;
import com.yule.admin.security.AdminSession;
import com.yule.admin.service.system.SystemAdminService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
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

    private final SystemAdminService systemAdminService;

    public SystemAdminController(SystemAdminService systemAdminService) {
        this.systemAdminService = systemAdminService;
    }

    @GetMapping("/admins")
    public ApiResponse<PageResult<Map<String, Object>>> admins(HttpServletRequest request,
                                                               @RequestParam(defaultValue = "1") int pageNum,
                                                               @RequestParam(defaultValue = "20") int pageSize) {
        return ApiResponse.success(systemAdminService.admins(currentSession(request), pageNum, pageSize));
    }

    @PostMapping("/admins")
    public ApiResponse<Void> createAdmin(@RequestBody AdminCreateRequestDTO body, HttpServletRequest request) {
        systemAdminService.createAdmin(currentSession(request), body, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @PutMapping("/admins/{id}")
    public ApiResponse<Void> updateAdmin(@PathVariable Long id, @RequestBody AdminUpdateRequestDTO body, HttpServletRequest request) {
        systemAdminService.updateAdmin(currentSession(request), id, body, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @PutMapping("/admins/{id}/roles")
    public ApiResponse<Void> assignAdminRoles(@PathVariable Long id, @RequestBody AdminAssignRolesRequestDTO body, HttpServletRequest request) {
        systemAdminService.assignAdminRoles(currentSession(request), id, body, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @GetMapping("/roles")
    public ApiResponse<List<Map<String, Object>>> roles(HttpServletRequest request) {
        return ApiResponse.success(systemAdminService.roles(currentSession(request)));
    }

    @PostMapping("/roles")
    public ApiResponse<Void> createRole(@RequestBody RoleCreateRequestDTO body, HttpServletRequest request) {
        systemAdminService.createRole(currentSession(request), body, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @PutMapping("/roles/{id}/menus")
    public ApiResponse<Void> assignMenus(@PathVariable Long id, @RequestBody RoleAssignMenusRequestDTO body, HttpServletRequest request) {
        systemAdminService.assignMenus(currentSession(request), id, body, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @GetMapping("/roles/{id}/menus")
    public ApiResponse<Map<String, Object>> roleMenus(@PathVariable Long id, HttpServletRequest request) {
        AdminSession session = currentSession(request);
        return ApiResponse.success(systemAdminService.roleMenus(session, id));
    }

    @GetMapping("/menus/tree")
    public ApiResponse<List<Map<String, Object>>> menus() {
        return ApiResponse.success(systemAdminService.menus());
    }

    @GetMapping("/oper-logs")
    public ApiResponse<PageResult<Map<String, Object>>> operLogs(@RequestParam(defaultValue = "1") int pageNum,
                                                                 @RequestParam(defaultValue = "20") int pageSize) {
        return ApiResponse.success(systemAdminService.operLogs(pageNum, pageSize));
    }

    @GetMapping("/login-logs")
    public ApiResponse<PageResult<Map<String, Object>>> loginLogs(@RequestParam(defaultValue = "1") int pageNum,
                                                                  @RequestParam(defaultValue = "20") int pageSize) {
        return ApiResponse.success(systemAdminService.loginLogs(pageNum, pageSize));
    }

    @GetMapping("/params")
    public ApiResponse<List<Map<String, Object>>> params() {
        return ApiResponse.success(systemAdminService.params());
    }

    @PutMapping("/params")
    public ApiResponse<Void> updateParams(@RequestBody List<Map<String, Object>> body, HttpServletRequest request) {
        systemAdminService.updateParams(currentSession(request), body, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @GetMapping("/message-templates")
    public ApiResponse<List<Map<String, Object>>> messageTemplates() {
        return ApiResponse.success(systemAdminService.messageTemplates());
    }

    @PostMapping("/message-templates")
    public ApiResponse<Void> createMessageTemplate(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        systemAdminService.createMessageTemplate(currentSession(request), body, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @PutMapping("/message-templates/{id}")
    public ApiResponse<Void> updateMessageTemplate(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        systemAdminService.updateMessageTemplate(currentSession(request), id, body, request.getRequestURI());
        return ApiResponse.success(null);
    }
}

