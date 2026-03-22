package com.yule.admin.controller;

import com.yule.admin.common.ApiResponse;
import com.yule.admin.common.PageResult;
import com.yule.admin.dto.order.admin.OrderAssignRequestDTO;
import com.yule.admin.dto.order.admin.OrderCancelRequestDTO;
import com.yule.admin.dto.order.admin.OrderExceptionRequestDTO;
import com.yule.admin.service.order.OrderAdminService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/orders")
public class OrderAdminController extends BaseAdminController {

    private final OrderAdminService orderAdminService;

    public OrderAdminController(OrderAdminService orderAdminService) {
        this.orderAdminService = orderAdminService;
    }

    @GetMapping
    public ApiResponse<PageResult<Map<String, Object>>> list(HttpServletRequest request,
                                                             @RequestParam(required = false) String orderNo,
                                                             @RequestParam(required = false) String userPhone,
                                                             @RequestParam(required = false) String runnerPhone,
                                                             @RequestParam(required = false) String serviceType,
                                                             @RequestParam(required = false) String orderStatus,
                                                             @RequestParam(required = false) Integer payStatus,
                                                             @RequestParam(required = false) Long schoolId,
                                                             @RequestParam(defaultValue = "1") int pageNum,
                                                             @RequestParam(defaultValue = "10") int pageSize) {
        return ApiResponse.success(orderAdminService.list(
            currentSession(request),
            orderNo,
            userPhone,
            runnerPhone,
            serviceType,
            orderStatus,
            payStatus,
            schoolId,
            pageNum,
            pageSize
        ));
    }

    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> detail(HttpServletRequest request, @PathVariable Long id) {
        return ApiResponse.success(orderAdminService.detail(currentSession(request), id));
    }

    @PostMapping("/{id}/assign")
    public ApiResponse<Void> assign(@PathVariable Long id, @RequestBody OrderAssignRequestDTO body, HttpServletRequest request) {
        orderAdminService.assign(currentSession(request), id, body, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @PostMapping("/{id}/cancel")
    public ApiResponse<Void> cancel(@PathVariable Long id, @RequestBody OrderCancelRequestDTO body, HttpServletRequest request) {
        orderAdminService.cancel(currentSession(request), id, body, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @PostMapping("/{id}/exception")
    public ApiResponse<Void> markException(@PathVariable Long id, @RequestBody OrderExceptionRequestDTO body, HttpServletRequest request) {
        orderAdminService.markException(currentSession(request), id, body, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @GetMapping("/{id}/logs")
    public ApiResponse<List<Map<String, Object>>> logs(HttpServletRequest request, @PathVariable Long id) {
        return ApiResponse.success(orderAdminService.logs(currentSession(request), id));
    }

    @GetMapping("/export")
    public ApiResponse<List<Map<String, Object>>> export(HttpServletRequest request,
                                                         @RequestParam(required = false) String orderStatus,
                                                         @RequestParam(required = false) Integer payStatus,
                                                         @RequestParam(required = false) Long schoolId) {
        return ApiResponse.success(orderAdminService.export(currentSession(request), orderStatus, payStatus, schoolId));
    }
}

