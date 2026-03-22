package com.yule.admin.service.coupon.impl;

import com.yule.admin.common.PageResult;
import com.yule.admin.common.PageUtils;
import com.yule.admin.mapper.common.LegacyStoreMapper;
import com.yule.admin.service.coupon.CouponUserAdminService;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class CouponUserAdminServiceImpl implements CouponUserAdminService {

    private final LegacyStoreMapper mapper;

    public CouponUserAdminServiceImpl(LegacyStoreMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public PageResult<Map<String, Object>> list(String keyword, String couponType, Integer status, int pageNum, int pageSize) {
        List<Map<String, Object>> records = buildUserCouponRecords(keyword, couponType, status);
        return PageUtils.page(records, pageNum, pageSize);
    }

    @Override
    public List<Map<String, Object>> export(String keyword, String couponType, Integer status) {
        return buildUserCouponRecords(keyword, couponType, status);
    }

    private List<Map<String, Object>> buildUserCouponRecords(String keyword, String couponType, Integer status) {
        return mapper.listUserCoupons().stream()
            .map(this::enrichUserCoupon)
            .filter(item -> matchKeyword(item, keyword))
            .filter(item -> !StringUtils.hasText(couponType) || Objects.equals(String.valueOf(item.get("couponType")), couponType))
            .filter(item -> status == null || Objects.equals(mapper.toInt(item.get("status")), status))
            .sorted(Comparator.comparing(item -> String.valueOf(item.get("receiveTime") == null ? LocalDateTime.MIN : item.get("receiveTime")), Comparator.reverseOrder()))
            .collect(Collectors.toCollection(ArrayList::new));
    }

    private Map<String, Object> enrichUserCoupon(Map<String, Object> coupon) {
        Map<String, Object> result = mapper.cloneRecord(coupon);
        Long userId = mapper.toLong(coupon.get("userId"));
        Long templateId = mapper.toLong(coupon.get("couponTemplateId"));
        Long orderId = mapper.toLong(coupon.get("orderId"));

        Map<String, Object> user = mapper.listUsers().stream()
            .filter(item -> Objects.equals(mapper.toLong(item.get("id")), userId))
            .findFirst()
            .orElse(null);
        Map<String, Object> template = mapper.listCouponTemplates().stream()
            .filter(item -> Objects.equals(mapper.toLong(item.get("id")), templateId))
            .findFirst()
            .orElse(null);
        Map<String, Object> order = mapper.listOrders().stream()
            .filter(item -> Objects.equals(mapper.toLong(item.get("id")), orderId))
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
        result.put("statusText", resolveStatusText(mapper.toInt(coupon.get("status"))));
        result.put("validPeriod", buildValidPeriod(coupon));
        return result;
    }

    private boolean matchKeyword(Map<String, Object> item, String keyword) {
        return !StringUtils.hasText(keyword)
            || mapper.containsText(item.get("id"), keyword)
            || mapper.containsText(item.get("userId"), keyword)
            || mapper.containsText(item.get("userNickname"), keyword)
            || mapper.containsText(item.get("userPhone"), keyword)
            || mapper.containsText(item.get("couponName"), keyword)
            || mapper.containsText(item.get("couponCode"), keyword);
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
