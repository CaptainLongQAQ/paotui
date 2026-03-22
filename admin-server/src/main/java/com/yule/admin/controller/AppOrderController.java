package com.yule.admin.controller;

import com.yule.admin.common.ApiResponse;
import com.yule.admin.dto.order.app.AppOrderCalcFeeRequestDTO;
import com.yule.admin.dto.order.app.AppOrderCommentRequestDTO;
import com.yule.admin.dto.order.app.AppOrderComplaintRequestDTO;
import com.yule.admin.dto.order.app.AppOrderCreateRequestDTO;
import com.yule.admin.dto.order.app.AppOrderPayCreateRequestDTO;
import com.yule.admin.security.AppSession;
import com.yule.admin.service.order.AppOrderService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/app")
@Validated
public class AppOrderController extends BaseAppController {

    private final AppOrderService appOrderService;

    public AppOrderController(AppOrderService appOrderService) {
        this.appOrderService = appOrderService;
    }

    @GetMapping("/order/create-config")
    public ApiResponse<java.util.Map<String, Object>> createConfig(HttpServletRequest request) {
        return ApiResponse.success(appOrderService.createConfig(currentSession(request)));
    }

    @PostMapping("/order/calc-fee")
    public ApiResponse<java.util.Map<String, Object>> calcFee(HttpServletRequest request, @RequestBody AppOrderCalcFeeRequestDTO body) {
        return ApiResponse.success(appOrderService.calcFee(currentSession(request), body));
    }

    @PostMapping("/order/express")
    public ApiResponse<java.util.Map<String, Object>> createExpress(HttpServletRequest request, @RequestBody AppOrderCreateRequestDTO body) {
        return ApiResponse.success(appOrderService.createExpress(currentSession(request), body));
    }

    @PostMapping("/order/takeout")
    public ApiResponse<java.util.Map<String, Object>> createTakeout(HttpServletRequest request, @RequestBody AppOrderCreateRequestDTO body) {
        return ApiResponse.success(appOrderService.createTakeout(currentSession(request), body));
    }

    @PostMapping("/order/buy")
    public ApiResponse<java.util.Map<String, Object>> createBuy(HttpServletRequest request, @RequestBody AppOrderCreateRequestDTO body) {
        return ApiResponse.success(appOrderService.createBuy(currentSession(request), body));
    }

    @PostMapping("/order/delivery")
    public ApiResponse<java.util.Map<String, Object>> createDelivery(HttpServletRequest request, @RequestBody AppOrderCreateRequestDTO body) {
        return ApiResponse.success(appOrderService.createDelivery(currentSession(request), body));
    }

    @PostMapping("/order/custom")
    public ApiResponse<java.util.Map<String, Object>> createCustom(HttpServletRequest request, @RequestBody AppOrderCreateRequestDTO body) {
        return ApiResponse.success(appOrderService.createCustom(currentSession(request), body));
    }

    @GetMapping("/order/my")
    public ApiResponse<java.util.List<java.util.Map<String, Object>>> myOrders(HttpServletRequest request,
                                                                                @RequestParam(defaultValue = "ALL") String status) {
        return ApiResponse.success(appOrderService.myOrders(currentSession(request), status));
    }

    @GetMapping("/order/{orderId}")
    public ApiResponse<java.util.Map<String, Object>> orderDetail(HttpServletRequest request, @PathVariable Long orderId) {
        return ApiResponse.success(appOrderService.orderDetail(currentSession(request), orderId));
    }

    @GetMapping("/order/{orderId}/logs")
    public ApiResponse<java.util.List<java.util.Map<String, Object>>> orderLogs(HttpServletRequest request, @PathVariable Long orderId) {
        return ApiResponse.success(appOrderService.orderLogs(currentSession(request), orderId));
    }

    @GetMapping("/order/{orderId}/runner-contact")
    public ApiResponse<java.util.Map<String, Object>> runnerContact(HttpServletRequest request, @PathVariable Long orderId) {
        return ApiResponse.success(appOrderService.runnerContact(currentSession(request), orderId));
    }

    @PostMapping("/order/{orderId}/cancel")
    public ApiResponse<Void> cancelOrder(HttpServletRequest request, @PathVariable Long orderId) {
        appOrderService.cancelOrder(currentSession(request), orderId);
        return ApiResponse.success(null);
    }

    @PostMapping("/order/{orderId}/confirm")
    public ApiResponse<Void> confirmOrder(HttpServletRequest request, @PathVariable Long orderId) {
        appOrderService.confirmOrder(currentSession(request), orderId);
        return ApiResponse.success(null);
    }

    @PostMapping("/order/{orderId}/recreate")
    public ApiResponse<java.util.Map<String, Object>> recreateOrder(HttpServletRequest request, @PathVariable Long orderId) {
        return ApiResponse.success(appOrderService.recreateOrder(currentSession(request), orderId));
    }

    @PostMapping("/pay/create")
    public ApiResponse<java.util.Map<String, Object>> payCreate(HttpServletRequest request, @RequestBody AppOrderPayCreateRequestDTO body) {
        return ApiResponse.success(appOrderService.payCreate(currentSession(request), body));
    }

    @GetMapping("/pay/result/{orderId}")
    public ApiResponse<java.util.Map<String, Object>> payResult(HttpServletRequest request, @PathVariable Long orderId) {
        return ApiResponse.success(appOrderService.payResult(currentSession(request), orderId));
    }

    @PostMapping("/pay/cancel-unpaid/{orderId}")
    public ApiResponse<Void> cancelUnpaid(HttpServletRequest request, @PathVariable Long orderId) {
        appOrderService.cancelUnpaid(currentSession(request), orderId);
        return ApiResponse.success(null);
    }

    @PostMapping("/comment")
    public ApiResponse<Void> comment(HttpServletRequest request, @RequestBody AppOrderCommentRequestDTO body) {
        appOrderService.comment(currentSession(request), body);
        return ApiResponse.success(null);
    }

    @GetMapping("/comment/my")
    public ApiResponse<java.util.List<java.util.Map<String, Object>>> myComments(HttpServletRequest request) {
        return ApiResponse.success(appOrderService.myComments(currentSession(request)));
    }

    @PostMapping("/complaint")
    public ApiResponse<java.util.Map<String, Object>> complaint(HttpServletRequest request, @RequestBody AppOrderComplaintRequestDTO body) {
        return ApiResponse.success(appOrderService.complaint(currentSession(request), body));
    }

    @GetMapping("/complaint/my")
    public ApiResponse<java.util.List<java.util.Map<String, Object>>> myComplaints(HttpServletRequest request) {
        return ApiResponse.success(appOrderService.myComplaints(currentSession(request)));
    }

    @GetMapping("/complaint/{id}")
    public ApiResponse<java.util.Map<String, Object>> complaintDetail(HttpServletRequest request, @PathVariable Long id) {
        return ApiResponse.success(appOrderService.complaintDetail(currentSession(request), id));
    }
}

