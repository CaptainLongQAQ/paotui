package com.yule.admin.controller;

import com.yule.admin.common.ApiResponse;
import com.yule.admin.common.PageResult;
import com.yule.admin.service.coupon.CouponAdminService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/coupon-templates")
public class CouponAdminController {

    private final CouponAdminService couponAdminService;

    public CouponAdminController(CouponAdminService couponAdminService) {
        this.couponAdminService = couponAdminService;
    }

    @GetMapping
    public ApiResponse<PageResult<Map<String, Object>>> list(@RequestParam(required = false) String keyword,
                                                             @RequestParam(required = false) String couponType,
                                                             @RequestParam(required = false) String status,
                                                             @RequestParam(required = false) String validStart,
                                                             @RequestParam(required = false) String validEnd,
                                                             @RequestParam(required = false) String sortProp,
                                                             @RequestParam(required = false) String sortOrder,
                                                             @RequestParam(defaultValue = "1") int pageNum,
                                                             @RequestParam(defaultValue = "10") int pageSize) {
        return couponAdminService.list(keyword, couponType, status, validStart, validEnd, sortProp, sortOrder, pageNum, pageSize);
    }

    @GetMapping("/check-name")
    public ApiResponse<Map<String, Object>> checkName(@RequestParam String couponName,
                                                      @RequestParam(required = false) Long excludeId) {
        return couponAdminService.checkName(couponName, excludeId);
    }

    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> detail(@PathVariable Long id) {
        return couponAdminService.detail(id);
    }

    @PostMapping
    public ApiResponse<Map<String, Object>> create(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        return couponAdminService.create(body, request);
    }

    @PutMapping("/{id}")
    public ApiResponse<Map<String, Object>> update(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        return couponAdminService.update(id, body, request);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id, @RequestParam(defaultValue = "logical") String mode, HttpServletRequest request) {
        return couponAdminService.delete(id, mode, request);
    }

    @PostMapping("/batch-delete")
    public ApiResponse<Map<String, Object>> batchDelete(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        return couponAdminService.batchDelete(body, request);
    }

    @GetMapping("/export")
    public ApiResponse<List<Map<String, Object>>> export(@RequestParam(required = false) String keyword,
                                                         @RequestParam(required = false) String couponType,
                                                         @RequestParam(required = false) String status,
                                                         @RequestParam(required = false) String validStart,
                                                         @RequestParam(required = false) String validEnd) {
        return couponAdminService.export(keyword, couponType, status, validStart, validEnd);
    }

    @PostMapping("/{id}/issue/preview")
    public ApiResponse<Map<String, Object>> previewIssue(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return couponAdminService.previewIssue(id, body);
    }

    @PostMapping("/{id}/issue")
    public ApiResponse<Map<String, Object>> issue(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        return couponAdminService.issue(id, body, request);
    }

    @GetMapping("/issue-logs")
    public ApiResponse<PageResult<Map<String, Object>>> issueLogs(@RequestParam(required = false) Long templateId,
                                                                  @RequestParam(required = false) String status,
                                                                  @RequestParam(defaultValue = "1") int pageNum,
                                                                  @RequestParam(defaultValue = "10") int pageSize) {
        return couponAdminService.issueLogs(templateId, status, pageNum, pageSize);
    }

    @GetMapping("/issue-logs/{id}")
    public ApiResponse<Map<String, Object>> issueLogDetail(@PathVariable Long id) {
        return couponAdminService.issueLogDetail(id);
    }

    @PostMapping("/issue-logs/{id}/retry")
    public ApiResponse<Map<String, Object>> retryIssue(@PathVariable Long id, HttpServletRequest request) {
        return couponAdminService.retryIssue(id, request);
    }

    @GetMapping("/users/search")
    public ApiResponse<List<Map<String, Object>>> searchUsers(@RequestParam(required = false) String keyword,
                                                              @RequestParam(defaultValue = "20") int limit) {
        return couponAdminService.searchUsers(keyword, limit);
    }
}
