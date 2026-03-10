package com.yule.admin.controller;

import com.yule.admin.common.ApiResponse;
import com.yule.admin.common.PageResult;
import com.yule.admin.common.PageUtils;
import com.yule.admin.store.InMemoryDataStore;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/coupon-users")
public class CouponUserAdminController extends BaseAdminController {

    private final InMemoryDataStore store;

    public CouponUserAdminController(InMemoryDataStore store) {
        this.store = store;
    }

    @GetMapping
    public ApiResponse<PageResult<Map<String, Object>>> list(@RequestParam(required = false) String keyword,
                                                             @RequestParam(required = false) String couponType,
                                                             @RequestParam(required = false) Integer status,
                                                             @RequestParam(defaultValue = "1") int pageNum,
                                                             @RequestParam(defaultValue = "10") int pageSize) {
        List<Map<String, Object>> records = buildUserCouponRecords(keyword, couponType, status);
        return ApiResponse.success(PageUtils.page(records, pageNum, pageSize));
    }

    @GetMapping("/export")
    public ApiResponse<List<Map<String, Object>>> export(@RequestParam(required = false) String keyword,
                                                         @RequestParam(required = false) String couponType,
                                                         @RequestParam(required = false) Integer status) {
        return ApiResponse.success(buildUserCouponRecords(keyword, couponType, status));
    }

    private List<Map<String, Object>> buildUserCouponRecords(String keyword, String couponType, Integer status) {
        return store.listUserCoupons().stream()
            .map(this::enrichUserCoupon)
            .filter(item -> matchKeyword(item, keyword))
            .filter(item -> !StringUtils.hasText(couponType) || Objects.equals(String.valueOf(item.get("couponType")), couponType))
            .filter(item -> status == null || Objects.equals(store.toInt(item.get("status")), status))
            .sorted(Comparator.comparing(item -> String.valueOf(item.get("receiveTime") == null ? LocalDateTime.MIN : item.get("receiveTime")), Comparator.reverseOrder()))
            .collect(Collectors.toCollection(ArrayList::new));
    }

    private Map<String, Object> enrichUserCoupon(Map<String, Object> coupon) {
        Map<String, Object> result = store.cloneRecord(coupon);
        Long userId = store.toLong(coupon.get("userId"));
        Long templateId = store.toLong(coupon.get("couponTemplateId"));
        Long orderId = store.toLong(coupon.get("orderId"));

        Map<String, Object> user = store.listUsers().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("id")), userId))
            .findFirst()
            .orElse(null);
        Map<String, Object> template = store.listCouponTemplates().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("id")), templateId))
            .findFirst()
            .orElse(null);
        Map<String, Object> order = store.listOrders().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("id")), orderId))
            .findFirst()
            .orElse(null);

        result.put("userNickname", user == null ? "-" : user.getOrDefault("nickname", "微信用户"));
        result.put("userPhone", user == null ? "-" : user.getOrDefault("phone", "-"));
        result.put("couponName", template == null ? "-" : template.getOrDefault("couponName", "优惠券"));
        result.put("couponType", template == null ? "-" : template.getOrDefault("couponType", "-"));
        result.put("thresholdAmount", template == null ? 0 : template.getOrDefault("thresholdAmount", 0));
        result.put("discountAmount", template == null ? 0 : template.getOrDefault("discountAmount", 0));
        result.put("discountRate", template == null ? null : template.get("discountRate"));
        result.put("maxDiscountAmount", template == null ? null : template.get("maxDiscountAmount"));
        result.put("orderNo", order == null ? "-" : order.getOrDefault("orderNo", "-"));
        result.put("statusText", resolveStatusText(store.toInt(coupon.get("status"))));
        result.put("validPeriod", buildValidPeriod(coupon));
        return result;
    }

    private boolean matchKeyword(Map<String, Object> item, String keyword) {
        return !StringUtils.hasText(keyword)
            || store.containsText(item.get("id"), keyword)
            || store.containsText(item.get("userId"), keyword)
            || store.containsText(item.get("userNickname"), keyword)
            || store.containsText(item.get("userPhone"), keyword)
            || store.containsText(item.get("couponName"), keyword)
            || store.containsText(item.get("couponCode"), keyword);
    }

    private String resolveStatusText(Integer status) {
        if (status == null) {
            return "未知";
        }
        return switch (status) {
            case 0 -> "未使用";
            case 1 -> "已使用";
            case 2 -> "已过期";
            default -> "未知";
        };
    }

    private String buildValidPeriod(Map<String, Object> coupon) {
        Object receiveTime = coupon.get("receiveTime");
        Object expireTime = coupon.get("expireTime");
        return String.valueOf(receiveTime == null ? "-" : receiveTime) + " ~ " + String.valueOf(expireTime == null ? "-" : expireTime);
    }
}