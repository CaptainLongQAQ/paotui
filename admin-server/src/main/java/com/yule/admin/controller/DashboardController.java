package com.yule.admin.controller;

import com.yule.admin.common.ApiResponse;
import com.yule.admin.store.InMemoryDataStore;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/dashboard")
public class DashboardController extends BaseAdminController {

    private final InMemoryDataStore store;

    public DashboardController(InMemoryDataStore store) {
        this.store = store;
    }

    @GetMapping("/overview")
    public ApiResponse<Map<String, Object>> overview(HttpServletRequest request,
                                                     @RequestParam(required = false) Long schoolId) {
        Set<Long> campusScope = resolveCampusScope(request, store, schoolId);
        Map<String, Object> result = new LinkedHashMap<>();
        long activeRunnerCount = store.listRunners().stream()
            .filter(item -> inScope(item.get("campusId"), request, campusScope))
            .filter(item -> store.toInt(item.get("serviceStatus")) == 1 && store.toInt(item.get("status")) == 1)
            .count();
        long waitingAuditCount = store.listRunnerApplies().stream()
            .filter(item -> inScope(item.get("campusId"), request, campusScope))
            .filter(item -> store.toInt(item.get("status")) == 0)
            .count();
        long waitingComplaintCount = store.listComplaints().stream()
            .filter(item -> {
                Long orderId = store.toLong(item.get("orderId"));
                Map<String, Object> order = store.listOrders().stream().filter(row -> store.toLong(row.get("id")).equals(orderId)).findFirst().orElse(null);
                return order != null && inScope(order.get("campusId"), request, campusScope) && store.toInt(item.get("status")) < 2;
            })
            .count();
        result.put("todayOrderCount", store.listOrders().stream()
            .filter(item -> inScope(item.get("campusId"), request, campusScope))
            .filter(item -> {
                var time = store.toLocalDateTime(item.get("createdTime"));
                return time != null && time.toLocalDate().equals(LocalDate.now());
            }).count());
        result.put("todayRevenue", store.listPayments().stream()
            .filter(item -> store.toInt(item.get("payStatus")) == 1)
            .filter(item -> {
                Long orderId = store.toLong(item.get("orderId"));
                Map<String, Object> order = store.listOrders().stream().filter(row -> store.toLong(row.get("id")).equals(orderId)).findFirst().orElse(null);
                if (order == null || !inScope(order.get("campusId"), request, campusScope)) {
                    return false;
                }
                var time = store.toLocalDateTime(item.get("createdTime"));
                return time != null && time.toLocalDate().equals(LocalDate.now());
            })
            .mapToDouble(item -> store.toDouble(item.get("payAmount")))
            .sum());
        result.put("activeRunnerCount", activeRunnerCount);
        result.put("waitingAuditCount", waitingAuditCount);
        result.put("waitingComplaintCount", waitingComplaintCount);
        result.put("totalUserCount", store.listUsers().stream()
            .filter(item -> inScope(item.get("campusId"), request, campusScope))
            .count());
        return ApiResponse.success(result);
    }

    @GetMapping("/order-trend")
    public ApiResponse<List<Map<String, Object>>> orderTrend(HttpServletRequest request,
                                                             @RequestParam(required = false) Long schoolId) {
        Set<Long> campusScope = resolveCampusScope(request, store, schoolId);
        List<Map<String, Object>> data = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate targetDate = LocalDate.now().minusDays(i);
            long count = store.listOrders().stream()
                .filter(item -> inScope(item.get("campusId"), request, campusScope))
                .filter(item -> {
                    var time = store.toLocalDateTime(item.get("createdTime"));
                    return time != null && time.toLocalDate().equals(targetDate);
                })
                .count();
            data.add(Map.of("date", targetDate.toString(), "count", count));
        }
        return ApiResponse.success(data);
    }

    @GetMapping("/revenue-trend")
    public ApiResponse<List<Map<String, Object>>> revenueTrend(HttpServletRequest request,
                                                               @RequestParam(required = false) Long schoolId) {
        Set<Long> campusScope = resolveCampusScope(request, store, schoolId);
        List<Map<String, Object>> data = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate targetDate = LocalDate.now().minusDays(i);
            double amount = store.listPayments().stream()
                .filter(item -> store.toInt(item.get("payStatus")) == 1)
                .filter(item -> {
                    Long orderId = store.toLong(item.get("orderId"));
                    Map<String, Object> order = store.listOrders().stream().filter(row -> store.toLong(row.get("id")).equals(orderId)).findFirst().orElse(null);
                    if (order == null || !inScope(order.get("campusId"), request, campusScope)) {
                        return false;
                    }
                    var time = store.toLocalDateTime(item.get("createdTime"));
                    return time != null && time.toLocalDate().equals(targetDate);
                })
                .mapToDouble(item -> store.toDouble(item.get("payAmount")))
                .sum();
            data.add(Map.of("date", targetDate.toString(), "amount", amount));
        }
        return ApiResponse.success(data);
    }

    @GetMapping("/service-distribution")
    public ApiResponse<List<Map<String, Object>>> serviceDistribution(HttpServletRequest request,
                                                                      @RequestParam(required = false) Long schoolId) {
        Set<Long> campusScope = resolveCampusScope(request, store, schoolId);
        List<Map<String, Object>> data = store.listServiceTypes().stream()
            .map(item -> {
                long count = store.listOrders().stream()
                    .filter(order -> inScope(order.get("campusId"), request, campusScope))
                    .filter(order -> store.toLong(order.get("serviceTypeId")).equals(store.toLong(item.get("id"))))
                    .count();
                return Map.of("serviceName", item.get("serviceName"), "count", count);
            })
            .toList();
        return ApiResponse.success(data);
    }

    private boolean inScope(Object campusId, HttpServletRequest request, Set<Long> campusScope) {
        return campusScope.contains(store.toLong(campusId));
    }
}
