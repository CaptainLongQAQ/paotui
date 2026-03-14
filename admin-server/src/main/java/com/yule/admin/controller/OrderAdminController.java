package com.yule.admin.controller;

import com.yule.admin.common.ApiResponse;
import com.yule.admin.common.PageResult;
import com.yule.admin.common.PageUtils;
import com.yule.admin.store.InMemoryDataStore;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.util.StringUtils;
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

    private final InMemoryDataStore store;

    public OrderAdminController(InMemoryDataStore store) {
        this.store = store;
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
        String normalizedServiceType = normalize(serviceType);
        String normalizedOrderStatus = normalize(orderStatus);
        Set<Long> campusScope = resolveCampusScope(request, store, schoolId);
        List<Map<String, Object>> records = store.listOrders().stream()
            .filter(item -> campusScope.contains(store.toLong(item.get("campusId"))))
            .map(store::enrichOrder)
            .map(item -> enrichSchoolCampus(store, item))
            .filter(item -> store.containsText(item.get("orderNo"), orderNo))
            .filter(item -> store.containsText(item.get("userPhone"), userPhone))
            .filter(item -> store.containsText(item.get("runnerPhone"), runnerPhone))
            .filter(item -> normalizedServiceType == null
                || Objects.equals(String.valueOf(item.get("bizType")), normalizedServiceType)
                || Objects.equals(String.valueOf(item.get("serviceName")), normalizedServiceType))
            .filter(item -> normalizedOrderStatus == null || Objects.equals(String.valueOf(item.get("orderStatus")), normalizedOrderStatus))
            .filter(item -> payStatus == null || Objects.equals(store.toInt(item.get("payStatus")), payStatus))
            .sorted((a, b) -> String.valueOf(b.get("createdTime")).compareTo(String.valueOf(a.get("createdTime"))))
            .collect(Collectors.toList());
        return ApiResponse.success(PageUtils.page(records, pageNum, pageSize));
    }

    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> detail(HttpServletRequest request, @PathVariable Long id) {
        Map<String, Object> order = store.getById("ord_order", id, "订单");
        requireCampusScope(request, store, order.get("campusId"), "无权查看该订单");
        Map<String, Object> result = enrichSchoolCampus(store, store.enrichOrder(order));
        result.put("logs", store.orderLogsByOrderId(id));
        result.put("paymentInfo", store.listPayments().stream().filter(item -> Objects.equals(store.toLong(item.get("orderId")), id)).findFirst().orElse(null));
        result.put("refundInfo", store.listRefunds().stream().filter(item -> Objects.equals(store.toLong(item.get("orderId")), id)).findFirst().orElse(null));
        result.put("complaintInfo", store.listComplaints().stream().filter(item -> Objects.equals(store.toLong(item.get("orderId")), id)).findFirst().orElse(null));
        return ApiResponse.success(result);
    }

    @PostMapping("/{id}/assign")
    public ApiResponse<Void> assign(@PathVariable Long id, @RequestBody AssignRequest body, HttpServletRequest request) {
        Map<String, Object> order = store.getById("ord_order", id, "订单");
        requireCampusScope(request, store, order.get("campusId"), "无权操作该订单");
        if (body.runnerId() == null) {
            throw new IllegalArgumentException("runnerId不能为空");
        }
        Map<String, Object> runner = store.getById("usr_runner_profile", body.runnerId(), "跑腿员");
        if (!Objects.equals(store.toLong(runner.get("campusId")), store.toLong(order.get("campusId")))) {
            throw new IllegalArgumentException("只能派单给同校区跑腿员");
        }

        order.put("runnerId", body.runnerId());
        order.put("dispatchMode", "assign");
        order.put("orderStatus", "ACCEPTED");
        order.put("acceptTime", LocalDateTime.now());
        order.put("updatedTime", LocalDateTime.now());
        store.updateRecord("ord_order", id, order);
        store.insertRecord("ord_order_assign", store.record("orderId", id, "assignType", "人工派单", "runnerId", body.runnerId(), "assignAdminId", currentAdminId(request), "assignStatus", 1, "remark", body.remark(), "createdTime", LocalDateTime.now()));
        store.insertRecord("ord_order_log", store.record("orderId", id, "fromStatus", "WAIT_ACCEPT", "toStatus", "ACCEPTED", "operRole", "admin", "operUserId", currentAdminId(request), "operUserName", currentSession(request).nickname(), "remark", body.remark() == null ? "后台人工派单" : body.remark(), "createdTime", LocalDateTime.now()));
        store.addOperLog(currentAdminId(request), "订单管理", "ORDER_ASSIGN", request.getRequestURI(), body.runnerId(), true, null);
        return ApiResponse.success(null);
    }

    @PostMapping("/{id}/cancel")
    public ApiResponse<Void> cancel(@PathVariable Long id, @RequestBody CancelRequest body, HttpServletRequest request) {
        Map<String, Object> order = store.getById("ord_order", id, "订单");
        requireCampusScope(request, store, order.get("campusId"), "无权操作该订单");
        String fromStatus = String.valueOf(order.get("orderStatus"));
        order.put("orderStatus", "CANCELED");
        order.put("cancelType", "平台取消");
        order.put("cancelReason", body.cancelReason());
        order.put("cancelTime", LocalDateTime.now());
        order.put("updatedTime", LocalDateTime.now());
        store.updateRecord("ord_order", id, order);
        store.insertRecord("ord_order_log", store.record("orderId", id, "fromStatus", fromStatus, "toStatus", "CANCELED", "operRole", "admin", "operUserId", currentAdminId(request), "operUserName", currentSession(request).nickname(), "remark", body.cancelReason(), "createdTime", LocalDateTime.now()));
        store.addOperLog(currentAdminId(request), "订单管理", "ORDER_CANCEL", request.getRequestURI(), body.cancelReason(), true, null);
        return ApiResponse.success(null);
    }

    @PostMapping("/{id}/exception")
    public ApiResponse<Void> markException(@PathVariable Long id, @RequestBody ExceptionRequest body, HttpServletRequest request) {
        Map<String, Object> order = store.getById("ord_order", id, "订单");
        requireCampusScope(request, store, order.get("campusId"), "无权操作该订单");
        order.put("remark", body.remark());
        order.put("updatedTime", LocalDateTime.now());
        store.updateRecord("ord_order", id, order);
        store.insertRecord("ord_order_log", store.record("orderId", id, "fromStatus", order.get("orderStatus"), "toStatus", order.get("orderStatus"), "operRole", "admin", "operUserId", currentAdminId(request), "operUserName", currentSession(request).nickname(), "remark", "异常标记：" + body.remark(), "createdTime", LocalDateTime.now()));
        store.addOperLog(currentAdminId(request), "订单管理", "ORDER_EXCEPTION", request.getRequestURI(), body.remark(), true, null);
        return ApiResponse.success(null);
    }

    @GetMapping("/{id}/logs")
    public ApiResponse<List<Map<String, Object>>> logs(HttpServletRequest request, @PathVariable Long id) {
        Map<String, Object> order = store.getById("ord_order", id, "订单");
        requireCampusScope(request, store, order.get("campusId"), "无权查看该订单日志");
        return ApiResponse.success(store.orderLogsByOrderId(id));
    }

    @GetMapping("/export")
    public ApiResponse<List<Map<String, Object>>> export(HttpServletRequest request,
                                                         @RequestParam(required = false) String orderStatus,
                                                         @RequestParam(required = false) Integer payStatus,
                                                         @RequestParam(required = false) Long schoolId) {
        String normalizedOrderStatus = normalize(orderStatus);
        Set<Long> campusScope = resolveCampusScope(request, store, schoolId);
        List<Map<String, Object>> records = store.listOrders().stream()
            .filter(item -> campusScope.contains(store.toLong(item.get("campusId"))))
            .map(store::enrichOrder)
            .map(item -> enrichSchoolCampus(store, item))
            .filter(item -> normalizedOrderStatus == null || Objects.equals(String.valueOf(item.get("orderStatus")), normalizedOrderStatus))
            .filter(item -> payStatus == null || Objects.equals(store.toInt(item.get("payStatus")), payStatus))
            .toList();
        return ApiResponse.success(records);
    }

    private String normalize(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    public record AssignRequest(Long runnerId, String remark) {
    }

    public record CancelRequest(String cancelReason) {
    }

    public record ExceptionRequest(String remark) {
    }
}
