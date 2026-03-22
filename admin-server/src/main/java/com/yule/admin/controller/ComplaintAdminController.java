package com.yule.admin.controller;

import com.yule.admin.common.ApiResponse;
import com.yule.admin.common.PageResult;
import com.yule.admin.dto.complaint.admin.ComplaintHandleRequestDTO;
import com.yule.admin.dto.complaint.admin.ComplaintLogRequestDTO;
import com.yule.admin.service.complaint.ComplaintAdminService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/complaints")
public class ComplaintAdminController extends BaseAdminController {

    private final ComplaintAdminService complaintAdminService;

    public ComplaintAdminController(ComplaintAdminService complaintAdminService) {
        this.complaintAdminService = complaintAdminService;
    }

    @GetMapping
    public ApiResponse<PageResult<Map<String, Object>>> list(HttpServletRequest request,
                                                             @RequestParam(required = false) Integer status,
                                                             @RequestParam(required = false) String keyword,
                                                             @RequestParam(required = false) Long schoolId,
                                                             @RequestParam(defaultValue = "1") int pageNum,
                                                             @RequestParam(defaultValue = "10") int pageSize) {
        return ApiResponse.success(complaintAdminService.list(currentSession(request), status, keyword, schoolId, pageNum, pageSize));
    }

    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> detail(HttpServletRequest request, @PathVariable Long id) {
        return ApiResponse.success(complaintAdminService.detail(currentSession(request), id));
    }

    @PostMapping("/{id}/handle")
    public ApiResponse<Void> handle(@PathVariable Long id, @RequestBody ComplaintHandleRequestDTO body, HttpServletRequest request) {
        complaintAdminService.handle(currentSession(request), id, body, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @PostMapping("/{id}/logs")
    public ApiResponse<Void> addLog(@PathVariable Long id, @RequestBody ComplaintLogRequestDTO body, HttpServletRequest request) {
        complaintAdminService.addLog(currentSession(request), id, body, request.getRequestURI());
        return ApiResponse.success(null);
    }
}

