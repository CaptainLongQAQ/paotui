package com.yule.admin.controller;

import com.yule.admin.common.ApiResponse;
import com.yule.admin.common.PageResult;
import com.yule.admin.service.user.UserAdminService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/users")
public class UserAdminController extends BaseAdminController {

    private final UserAdminService userAdminService;

    public UserAdminController(UserAdminService userAdminService) {
        this.userAdminService = userAdminService;
    }

    @GetMapping
    public ApiResponse<PageResult<Map<String, Object>>> list(HttpServletRequest request,
                                                             @RequestParam(required = false) String keyword,
                                                             @RequestParam(required = false) Integer status,
                                                             @RequestParam(required = false) Long schoolId,
                                                             @RequestParam(defaultValue = "1") int pageNum,
                                                             @RequestParam(defaultValue = "10") int pageSize) {
        return ApiResponse.success(userAdminService.list(currentSession(request), keyword, status, schoolId, pageNum, pageSize));
    }

    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> detail(HttpServletRequest request, @PathVariable Long id) {
        return ApiResponse.success(userAdminService.detail(currentSession(request), id));
    }

    @PutMapping("/{id}/status")
    public ApiResponse<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status, HttpServletRequest request) {
        userAdminService.updateStatus(currentSession(request), id, status, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @PutMapping("/{id}/blacklist")
    public ApiResponse<Void> blacklist(@PathVariable Long id, @RequestParam Integer blacklisted, HttpServletRequest request) {
        userAdminService.blacklist(currentSession(request), id, blacklisted, request.getRequestURI());
        return ApiResponse.success(null);
    }
}

