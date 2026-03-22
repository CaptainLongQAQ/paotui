package com.yule.admin.controller;

import com.yule.admin.common.ApiResponse;
import com.yule.admin.dto.runner.app.AppRunnerApplyRequestDTO;
import com.yule.admin.dto.runner.app.AppRunnerOrderActionRequestDTO;
import com.yule.admin.dto.runner.app.AppRunnerUpdateServiceStatusRequestDTO;
import com.yule.admin.dto.runner.app.AppRunnerWithdrawRequestDTO;
import com.yule.admin.service.runner.AppRunnerService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/app/runner")
@Validated
public class AppRunnerController {

    private final AppRunnerService appRunnerService;

    public AppRunnerController(AppRunnerService appRunnerService) {
        this.appRunnerService = appRunnerService;
    }

    @GetMapping("/status")
    public ApiResponse<Map<String, Object>> status(HttpServletRequest request) {
        return appRunnerService.status(request);
    }

    @PostMapping("/apply")
    public ApiResponse<Map<String, Object>> apply(HttpServletRequest request, @RequestBody AppRunnerApplyRequestDTO body) {
        return appRunnerService.apply(request, body);
    }

    @GetMapping("/apply/detail")
    public ApiResponse<Map<String, Object>> applyDetail(HttpServletRequest request) {
        return appRunnerService.applyDetail(request);
    }

    @GetMapping("/order-hall")
    public ApiResponse<List<Map<String, Object>>> orderHall(HttpServletRequest request) {
        return appRunnerService.orderHall(request);
    }

    @GetMapping("/order-hall/{orderId}")
    public ApiResponse<Map<String, Object>> hallOrderDetail(HttpServletRequest request, @PathVariable Long orderId) {
        return appRunnerService.hallOrderDetail(request, orderId);
    }

    @PostMapping("/orders/{orderId}/accept")
    public ApiResponse<Map<String, Object>> acceptOrder(HttpServletRequest request, @PathVariable Long orderId) {
        return appRunnerService.acceptOrder(request, orderId);
    }

    @GetMapping("/orders")
    public ApiResponse<List<Map<String, Object>>> myOrders(HttpServletRequest request) {
        return appRunnerService.myOrders(request);
    }

    @GetMapping("/orders/{orderId}")
    public ApiResponse<Map<String, Object>> myOrderDetail(HttpServletRequest request, @PathVariable Long orderId) {
        return appRunnerService.myOrderDetail(request, orderId);
    }

    @PostMapping("/orders/{orderId}/{action}")
    public ApiResponse<Map<String, Object>> updateOrder(HttpServletRequest request,
                                                        @PathVariable Long orderId,
                                                        @PathVariable String action,
                                                        @RequestBody(required = false) AppRunnerOrderActionRequestDTO body) {
        return appRunnerService.updateOrder(request, orderId, action, body);
    }

    @GetMapping("/income/overview")
    public ApiResponse<Map<String, Object>> incomeOverview(HttpServletRequest request) {
        return appRunnerService.incomeOverview(request);
    }

    @GetMapping("/income/list")
    public ApiResponse<List<Map<String, Object>>> incomeList(HttpServletRequest request) {
        return appRunnerService.incomeList(request);
    }

    @PostMapping("/income/withdraw")
    public ApiResponse<Map<String, Object>> applyWithdraw(HttpServletRequest request, @RequestBody(required = false) AppRunnerWithdrawRequestDTO body) {
        return appRunnerService.applyWithdraw(request, body);
    }

    @GetMapping("/profile")
    public ApiResponse<Map<String, Object>> profile(HttpServletRequest request) {
        return appRunnerService.profile(request);
    }

    @PutMapping("/profile/service-status")
    public ApiResponse<Map<String, Object>> updateServiceStatus(HttpServletRequest request, @RequestBody AppRunnerUpdateServiceStatusRequestDTO body) {
        return appRunnerService.updateServiceStatus(request, body);
    }

    @GetMapping("/comments")
    public ApiResponse<List<Map<String, Object>>> comments(HttpServletRequest request) {
        return appRunnerService.comments(request);
    }
}
