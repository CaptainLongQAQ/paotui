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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/users")
public class UserAdminController extends BaseAdminController {

    private final InMemoryDataStore store;

    public UserAdminController(InMemoryDataStore store) {
        this.store = store;
    }

    @GetMapping
    public ApiResponse<PageResult<Map<String, Object>>> list(HttpServletRequest request,
                                                             @RequestParam(required = false) String keyword,
                                                             @RequestParam(required = false) Integer status,
                                                             @RequestParam(required = false) Long schoolId,
                                                             @RequestParam(defaultValue = "1") int pageNum,
                                                             @RequestParam(defaultValue = "10") int pageSize) {
        Set<Long> campusScope = resolveCampusScope(request, store, schoolId);
        List<Map<String, Object>> records = store.listUsers().stream()
            .filter(item -> campusScope.contains(store.toLong(item.get("campusId"))))
            .filter(item -> store.containsText(item.get("userNo"), keyword)
                || store.containsText(item.get("nickname"), keyword)
                || store.containsText(item.get("phone"), keyword))
            .filter(item -> status == null || Objects.equals(store.toInt(item.get("status")), status))
            .sorted((a, b) -> String.valueOf(b.get("createdTime")).compareTo(String.valueOf(a.get("createdTime"))))
            .map(item -> {
                Map<String, Object> result = enrichSchoolCampus(store, item);
                long orderCount = store.listOrders().stream()
                    .filter(order -> Objects.equals(store.toLong(order.get("userId")), store.toLong(item.get("id"))))
                    .count();
                result.put("orderCount", orderCount);
                result.put("isBlacklisted", store.toInt(item.get("status")) == 0 ? 1 : 0);
                return result;
            })
            .collect(Collectors.toList());
        return ApiResponse.success(PageUtils.page(records, pageNum, pageSize));
    }

    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> detail(HttpServletRequest request, @PathVariable Long id) {
        Map<String, Object> user = store.getById("usr_user", id, "用户");
        requireCampusScope(request, store, user.get("campusId"), "无权查看该用户");
        Map<String, Object> result = enrichSchoolCampus(store, user);
        result.put("realnameInfo", store.listUserRealnames().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("userId")), id))
            .findFirst()
            .orElse(null));
        result.put("addresses", store.listUserAddresses().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("userId")), id))
            .toList());
        result.put("orders", store.listOrders().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("userId")), id))
            .map(store::enrichOrder)
            .toList());
        result.put("complaints", store.listComplaints().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("userId")), id))
            .toList());
        return ApiResponse.success(result);
    }

    @PutMapping("/{id}/status")
    public ApiResponse<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status, HttpServletRequest request) {
        Map<String, Object> user = store.getById("usr_user", id, "用户");
        requireCampusScope(request, store, user.get("campusId"), "无权操作该用户");
        user.put("status", status);
        user.put("updatedTime", LocalDateTime.now());
        store.updateRecord("usr_user", id, user);
        store.addOperLog(currentAdminId(request), "用户管理", "UPDATE_USER_STATUS", request.getRequestURI(), status, true, null);
        return ApiResponse.success(null);
    }

    @PutMapping("/{id}/blacklist")
    public ApiResponse<Void> blacklist(@PathVariable Long id, @RequestParam Integer blacklisted, HttpServletRequest request) {
        Map<String, Object> user = store.getById("usr_user", id, "用户");
        requireCampusScope(request, store, user.get("campusId"), "无权操作该用户");
        user.put("status", blacklisted != null && blacklisted == 1 ? 0 : 1);
        user.put("updatedTime", LocalDateTime.now());
        store.updateRecord("usr_user", id, user);
        store.addOperLog(currentAdminId(request), "用户管理", "USER_BLACKLIST", request.getRequestURI(), blacklisted, true, null);
        return ApiResponse.success(null);
    }
}
