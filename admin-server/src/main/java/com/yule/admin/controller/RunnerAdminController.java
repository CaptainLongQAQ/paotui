package com.yule.admin.controller;

import com.yule.admin.common.ApiResponse;
import com.yule.admin.common.PageResult;
import com.yule.admin.dto.runner.admin.RunnerPunishRequestDTO;
import com.yule.admin.dto.runner.admin.RunnerRejectRequestDTO;
import com.yule.admin.dto.runner.admin.RunnerUpdateRequestDTO;
import com.yule.admin.service.runner.RunnerAdminService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RunnerAdminController extends BaseAdminController {

    private final RunnerAdminService runnerAdminService;

    public RunnerAdminController(RunnerAdminService runnerAdminService) {
        this.runnerAdminService = runnerAdminService;
    }

    @GetMapping("/api/admin/runner-applies")
    public ApiResponse<PageResult<Map<String, Object>>> applyList(HttpServletRequest request,
                                                                  @RequestParam(required = false) Integer status,
                                                                  @RequestParam(required = false) String keyword,
                                                                  @RequestParam(required = false) Long schoolId,
                                                                  @RequestParam(defaultValue = "1") int pageNum,
                                                                  @RequestParam(defaultValue = "10") int pageSize) {
        return ApiResponse.success(runnerAdminService.applyList(currentSession(request), status, keyword, schoolId, pageNum, pageSize));
    }

    @GetMapping("/api/admin/runner-applies/{id}")
    public ApiResponse<Map<String, Object>> applyDetail(HttpServletRequest request, @PathVariable Long id) {
        return ApiResponse.success(runnerAdminService.applyDetail(currentSession(request), id));
    }

    @PostMapping("/api/admin/runner-applies/{id}/approve")
    public ApiResponse<Void> approve(@PathVariable Long id, HttpServletRequest request) {
        runnerAdminService.approve(currentSession(request), id, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @PostMapping("/api/admin/runner-applies/{id}/reject")
    public ApiResponse<Void> reject(@PathVariable Long id, @RequestBody RunnerRejectRequestDTO body, HttpServletRequest request) {
        runnerAdminService.reject(currentSession(request), id, body, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @GetMapping("/api/admin/runners")
    public ApiResponse<PageResult<Map<String, Object>>> runnerList(HttpServletRequest request,
                                                                   @RequestParam(required = false) String keyword,
                                                                   @RequestParam(required = false) Integer status,
                                                                   @RequestParam(required = false) Long schoolId,
                                                                   @RequestParam(required = false) Long campusId,
                                                                   @RequestParam(defaultValue = "1") int pageNum,
                                                                   @RequestParam(defaultValue = "10") int pageSize) {
        return ApiResponse.success(runnerAdminService.runnerList(currentSession(request), keyword, status, schoolId, campusId, pageNum, pageSize));
    }

    @GetMapping("/api/admin/runners/campuses")
    public ApiResponse<List<Map<String, Object>>> campusOptions(HttpServletRequest request) {
        return ApiResponse.success(runnerAdminService.campusOptions(currentSession(request)));
    }

    @GetMapping("/api/admin/runners/{id}")
    public ApiResponse<Map<String, Object>> runnerDetail(HttpServletRequest request, @PathVariable Long id) {
        return ApiResponse.success(runnerAdminService.runnerDetail(currentSession(request), id));
    }

    @PutMapping("/api/admin/runners/{id}")
    public ApiResponse<Void> updateRunner(@PathVariable Long id, @RequestBody RunnerUpdateRequestDTO body, HttpServletRequest request) {
        runnerAdminService.updateRunner(currentSession(request), id, body, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @PutMapping("/api/admin/runners/{id}/service-status")
    public ApiResponse<Void> updateServiceStatus(@PathVariable Long id, @RequestParam Integer serviceStatus, HttpServletRequest request) {
        runnerAdminService.updateServiceStatus(currentSession(request), id, serviceStatus, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @PostMapping("/api/admin/runners/{id}/punish")
    public ApiResponse<Void> punish(@PathVariable Long id, @RequestBody RunnerPunishRequestDTO body, HttpServletRequest request) {
        runnerAdminService.punish(currentSession(request), id, body, request.getRequestURI());
        return ApiResponse.success(null);
    }
}
