package com.yule.admin.controller;

import com.yule.admin.common.ApiResponse;
import com.yule.admin.common.PageResult;
import com.yule.admin.dto.finance.admin.FinanceApplyRefundRequestDTO;
import com.yule.admin.dto.finance.admin.FinanceRejectWithdrawRequestDTO;
import com.yule.admin.service.finance.FinanceAdminService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class FinanceAdminController extends BaseAdminController {

    private final FinanceAdminService financeAdminService;

    public FinanceAdminController(FinanceAdminService financeAdminService) {
        this.financeAdminService = financeAdminService;
    }

    @GetMapping("/api/admin/payments")
    public ApiResponse<PageResult<Map<String, Object>>> payments(HttpServletRequest request,
                                                                 @RequestParam(required = false) String keyword,
                                                                 @RequestParam(required = false) Integer status,
                                                                 @RequestParam(required = false) Long schoolId,
                                                                 @RequestParam(defaultValue = "1") int pageNum,
                                                                 @RequestParam(defaultValue = "10") int pageSize) {
        return ApiResponse.success(financeAdminService.payments(currentSession(request), keyword, status, schoolId, pageNum, pageSize));
    }

    @GetMapping("/api/admin/refunds")
    public ApiResponse<PageResult<Map<String, Object>>> refunds(HttpServletRequest request,
                                                                @RequestParam(required = false) String keyword,
                                                                @RequestParam(required = false) Integer status,
                                                                @RequestParam(required = false) Long schoolId,
                                                                @RequestParam(defaultValue = "1") int pageNum,
                                                                @RequestParam(defaultValue = "10") int pageSize) {
        return ApiResponse.success(financeAdminService.refunds(currentSession(request), keyword, status, schoolId, pageNum, pageSize));
    }

    @PostMapping("/api/admin/refunds/apply")
    public ApiResponse<Void> applyRefund(@RequestBody FinanceApplyRefundRequestDTO body, HttpServletRequest request) {
        financeAdminService.applyRefund(currentSession(request), body, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @GetMapping("/api/admin/runner-incomes")
    public ApiResponse<PageResult<Map<String, Object>>> runnerIncomes(HttpServletRequest request,
                                                                      @RequestParam(required = false) String keyword,
                                                                      @RequestParam(required = false) Long schoolId,
                                                                      @RequestParam(defaultValue = "1") int pageNum,
                                                                      @RequestParam(defaultValue = "10") int pageSize) {
        return ApiResponse.success(financeAdminService.runnerIncomes(currentSession(request), keyword, schoolId, pageNum, pageSize));
    }

    @GetMapping("/api/admin/withdraws")
    public ApiResponse<PageResult<Map<String, Object>>> withdraws(HttpServletRequest request,
                                                                  @RequestParam(required = false) Integer status,
                                                                  @RequestParam(required = false) String keyword,
                                                                  @RequestParam(required = false) Long schoolId,
                                                                  @RequestParam(defaultValue = "1") int pageNum,
                                                                  @RequestParam(defaultValue = "10") int pageSize) {
        return ApiResponse.success(financeAdminService.withdraws(currentSession(request), status, keyword, schoolId, pageNum, pageSize));
    }

    @PostMapping("/api/admin/withdraws/{id}/approve")
    public ApiResponse<Void> approveWithdraw(@PathVariable Long id, HttpServletRequest request) {
        financeAdminService.approveWithdraw(currentSession(request), id, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @PostMapping("/api/admin/withdraws/{id}/reject")
    public ApiResponse<Void> rejectWithdraw(@PathVariable Long id, @RequestBody FinanceRejectWithdrawRequestDTO body, HttpServletRequest request) {
        financeAdminService.rejectWithdraw(currentSession(request), id, body, request.getRequestURI());
        return ApiResponse.success(null);
    }
}

