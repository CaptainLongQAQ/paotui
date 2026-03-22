package com.yule.admin.service.coupon.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yule.admin.common.ApiResponse;
import com.yule.admin.common.BizException;
import com.yule.admin.common.PageResult;
import com.yule.admin.common.PageUtils;
import com.yule.admin.controller.BaseAdminController;
import com.yule.admin.mapper.common.LegacyStoreMapper;
import com.yule.admin.service.coupon.CouponAdminService;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Collectors;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.stereotype.Service;

@Service
public class CouponAdminServiceImpl extends BaseAdminController implements CouponAdminService {

    private static final List<String> SUPPORTED_TYPES = List.of("满减", "折扣", "免运费");
    private static final Map<String, String> ISSUE_MODE_LABELS = Map.of(
        "ALL_USERS", "全部用户",
        "MEMBER_LEVEL", "按会员等级",
        "REGISTER_TIME", "按注册时间",
        "CONSUME_FREQUENCY", "按消费频次",
        "DESIGNATED_USERS", "指定用户"
    );

    private final LegacyStoreMapper store;
    private final ObjectMapper objectMapper;
    private final Map<Long, ReentrantLock> issueLocks = new ConcurrentHashMap<>();

    public CouponAdminServiceImpl(LegacyStoreMapper store, ObjectMapper objectMapper) {
        this.store = store;
        this.objectMapper = objectMapper;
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
        LocalDateTime filterStart = parseDateTime(validStart, false);
        LocalDateTime filterEnd = parseDateTime(validEnd, true);
        List<Map<String, Object>> records = store.listCouponTemplates().stream()
            .map(this::enrichTemplateSummary)
            .filter(item -> matchTemplateKeyword(item, keyword))
            .filter(item -> !StringUtils.hasText(couponType) || Objects.equals(String.valueOf(item.get("couponType")), couponType))
            .filter(item -> !StringUtils.hasText(status) || Objects.equals(String.valueOf(item.get("statusCode")), status))
            .filter(item -> matchValidRange(item, filterStart, filterEnd))
            .collect(Collectors.toCollection(ArrayList::new));
        sortTemplates(records, sortProp, sortOrder);
        return ApiResponse.success(PageUtils.page(records, pageNum, pageSize));
    }

    @GetMapping("/check-name")
    public ApiResponse<Map<String, Object>> checkName(@RequestParam String couponName,
                                                      @RequestParam(required = false) Long excludeId) {
        boolean duplicate = store.listCouponTemplates().stream()
            .filter(item -> store.toInt(item.get("deleted")) != 1)
            .filter(item -> !Objects.equals(store.toLong(item.get("id")), excludeId))
            .anyMatch(item -> Objects.equals(normalizeText(item.get("couponName")), normalizeText(couponName)));
        return ApiResponse.success(Map.of("duplicate", duplicate));
    }

    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> detail(@PathVariable Long id) {
        Map<String, Object> template = store.getById("mkt_coupon_template", id, "优惠券模板");
        Map<String, Object> result = enrichTemplateSummary(template);
        List<Map<String, Object>> userCoupons = couponRecordsByTemplateId(id);
        List<Long> orderIds = userCoupons.stream().map(item -> store.toLong(item.get("orderId"))).filter(Objects::nonNull).distinct().toList();
        List<Map<String, Object>> relatedOrders = store.listOrders().stream()
            .filter(item -> orderIds.contains(store.toLong(item.get("id"))))
            .map(store::enrichOrder)
            .sorted(Comparator.comparing(item -> toSortString(item.get("createdTime")), Comparator.reverseOrder()))
            .toList();
        List<Map<String, Object>> receiveUsers = userCoupons.stream()
            .sorted(Comparator.comparing(item -> toSortString(item.get("receiveTime")), Comparator.reverseOrder()))
            .limit(20)
            .map(this::enrichUserCouponRow)
            .toList();
        List<Map<String, Object>> issueLogs = store.listCouponIssueLogs().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("templateId")), id))
            .map(this::enrichIssueLog)
            .sorted(Comparator.comparing(item -> toSortString(item.get("createdTime")), Comparator.reverseOrder()))
            .toList();
        result.put("serviceScopes", parseStringList(result.get("serviceScopeJson")));
        result.put("applicableRanges", parseStringList(result.get("applicableRangeJson")));
        result.put("statistics", buildStatistics(result));
        result.put("recentCoupons", receiveUsers);
        result.put("relatedOrders", relatedOrders);
        result.put("issueLogs", issueLogs);
        return ApiResponse.success(result);
    }

    @PostMapping
    public ApiResponse<Map<String, Object>> create(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        validateTemplatePayload(body, null);
        assertUniqueCouponName(body.get("couponName"), null);
        Map<String, Object> template = new LinkedHashMap<>();
        applyTemplatePayload(template, body, true);
        Map<String, Object> created = store.insertRecord("mkt_coupon_template", template);
        store.addOperLog(currentAdminId(request), "优惠券管理", "CREATE_COUPON_TEMPLATE", request.getRequestURI(), body, true, null);
        return ApiResponse.success("创建成功", enrichTemplateSummary(created));
    }

    @PutMapping("/{id}")
    public ApiResponse<Map<String, Object>> update(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        Map<String, Object> template = store.getById("mkt_coupon_template", id, "优惠券模板");
        validateTemplatePayload(body, template);
        assertUniqueCouponName(body.get("couponName"), id);
        applyTemplatePayload(template, body, false);
        store.updateRecord("mkt_coupon_template", id, template);
        store.addOperLog(currentAdminId(request), "优惠券管理", "UPDATE_COUPON_TEMPLATE", request.getRequestURI(), body, true, null);
        return ApiResponse.success("更新成功", enrichTemplateSummary(template));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id, @RequestParam(defaultValue = "logical") String mode, HttpServletRequest request) {
        Map<String, Object> template = store.getById("mkt_coupon_template", id, "优惠券模板");
        deleteTemplateInternal(template, normalizeDeleteMode(mode), request.getRequestURI(), currentAdminId(request));
        return ApiResponse.success(null);
    }

    @PostMapping("/batch-delete")
    public ApiResponse<Map<String, Object>> batchDelete(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        List<Long> ids = toLongList(body.get("ids"));
        if (ids.isEmpty()) {
            throw new BizException("请选择需要删除的优惠券");
        }
        String mode = normalizeDeleteMode(body.get("mode"));
        int successCount = 0;
        List<Map<String, Object>> failures = new ArrayList<>();
        for (Long id : ids) {
            try {
                Map<String, Object> template = store.getById("mkt_coupon_template", id, "优惠券模板");
                deleteTemplateInternal(template, mode, request.getRequestURI(), currentAdminId(request));
                successCount++;
            } catch (Exception exception) {
                failures.add(Map.of("id", id, "reason", exception.getMessage()));
            }
        }
        store.addOperLog(currentAdminId(request), "优惠券管理", "BATCH_DELETE_COUPON_TEMPLATE", request.getRequestURI(), body, true, null);
        return ApiResponse.success(Map.of("successCount", successCount, "failCount", failures.size(), "failures", failures));
    }

    @GetMapping("/export")
    public ApiResponse<List<Map<String, Object>>> export(@RequestParam(required = false) String keyword,
                                                         @RequestParam(required = false) String couponType,
                                                         @RequestParam(required = false) String status,
                                                         @RequestParam(required = false) String validStart,
                                                         @RequestParam(required = false) String validEnd) {
        LocalDateTime filterStart = parseDateTime(validStart, false);
        LocalDateTime filterEnd = parseDateTime(validEnd, true);
        List<Map<String, Object>> records = store.listCouponTemplates().stream()
            .map(this::enrichTemplateSummary)
            .filter(item -> matchTemplateKeyword(item, keyword))
            .filter(item -> !StringUtils.hasText(couponType) || Objects.equals(String.valueOf(item.get("couponType")), couponType))
            .filter(item -> !StringUtils.hasText(status) || Objects.equals(String.valueOf(item.get("statusCode")), status))
            .filter(item -> matchValidRange(item, filterStart, filterEnd))
            .sorted(Comparator.comparing(item -> toSortString(item.get("createdTime")), Comparator.reverseOrder()))
            .toList();
        return ApiResponse.success(records);
    }

    @PostMapping("/{id}/issue/preview")
    public ApiResponse<Map<String, Object>> previewIssue(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Map<String, Object> template = store.getById("mkt_coupon_template", id, "优惠券模板");
        List<Map<String, Object>> targets = resolveTargetUsers(body);
        int availableStock = availableStock(template);
        List<Map<String, Object>> previewUsers = targets.stream().limit(10).map(this::toUserPreview).toList();
        List<String> warnings = new ArrayList<>();
        if (targets.isEmpty()) warnings.add("当前筛选条件未命中任何用户");
        if (targets.size() > availableStock) warnings.add("库存不足，实际可发放数量小于目标用户数");
        return ApiResponse.success(Map.of(
            "targetCount", targets.size(),
            "availableStock", availableStock,
            "estimatedDeductStock", Math.min(targets.size(), availableStock),
            "estimatedRemainingStock", Math.max(availableStock - targets.size(), 0),
            "stockEnough", availableStock >= targets.size(),
            "warnings", warnings,
            "issueMode", normalizeIssueMode(body.get("issueMode")),
            "issueModeLabel", ISSUE_MODE_LABELS.getOrDefault(normalizeIssueMode(body.get("issueMode")), "指定用户"),
            "previewUsers", previewUsers,
            "template", enrichTemplateSummary(template)
        ));
    }    @PostMapping("/{id}/issue")
    public ApiResponse<Map<String, Object>> issue(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        Map<String, Object> template = store.getById("mkt_coupon_template", id, "优惠券模板");
        if (store.toInt(template.get("deleted")) == 1) throw new BizException("已删除的优惠券不可发放");
        if (availableStock(template) <= 0) throw new BizException("优惠券库存不足，无法继续发放");
        List<Map<String, Object>> targets = resolveTargetUsers(body);
        if (targets.isEmpty()) throw new BizException("请先选择目标用户");
        Map<String, Object> task = createIssueTask(id, body, targets, request);
        Long adminId = currentAdminId(request);
        CompletableFuture.runAsync(() -> executeIssueTask(store.toLong(task.get("id")), id, body, targets, adminId));
        store.addOperLog(adminId, "优惠券管理", "ISSUE_COUPON_TEMPLATE", request.getRequestURI(), body, true, null);
        return ApiResponse.success("发放任务已创建", Map.of("taskId", task.get("id"), "batchNo", task.get("batchNo")));
    }

    @GetMapping("/issue-logs")
    public ApiResponse<PageResult<Map<String, Object>>> issueLogs(@RequestParam(required = false) Long templateId,
                                                                  @RequestParam(required = false) String status,
                                                                  @RequestParam(defaultValue = "1") int pageNum,
                                                                  @RequestParam(defaultValue = "10") int pageSize) {
        List<Map<String, Object>> records = store.listCouponIssueLogs().stream()
            .filter(item -> templateId == null || Objects.equals(store.toLong(item.get("templateId")), templateId))
            .filter(item -> !StringUtils.hasText(status) || Objects.equals(String.valueOf(item.get("taskStatus")), status))
            .map(this::enrichIssueLog)
            .sorted(Comparator.comparing(item -> toSortString(item.get("createdTime")), Comparator.reverseOrder()))
            .collect(Collectors.toCollection(ArrayList::new));
        return ApiResponse.success(PageUtils.page(records, pageNum, pageSize));
    }

    @GetMapping("/issue-logs/{id}")
    public ApiResponse<Map<String, Object>> issueLogDetail(@PathVariable Long id) {
        Map<String, Object> log = store.getById("mkt_coupon_issue_log", id, "发放任务");
        return ApiResponse.success(enrichIssueLog(log));
    }

    @PostMapping("/issue-logs/{id}/retry")
    public ApiResponse<Map<String, Object>> retryIssue(@PathVariable Long id, HttpServletRequest request) {
        Map<String, Object> log = store.getById("mkt_coupon_issue_log", id, "发放任务");
        List<Map<String, Object>> failures = parseObjectList(log.get("failureDetailsJson"));
        if (failures.isEmpty()) throw new BizException("当前任务没有可重试的失败记录");
        List<Long> failedUserIds = failures.stream().map(item -> store.toLong(item.get("userId"))).filter(Objects::nonNull).distinct().toList();
        if (failedUserIds.isEmpty()) throw new BizException("失败记录中未找到有效用户");
        Map<String, Object> retryBody = new LinkedHashMap<>(parseObjectMap(log.get("filtersJson")));
        retryBody.put("issueMode", "DESIGNATED_USERS");
        retryBody.put("userIds", failedUserIds);
        List<Map<String, Object>> targets = resolveUsersByIds(failedUserIds);
        Map<String, Object> task = createIssueTask(store.toLong(log.get("templateId")), retryBody, targets, request);
        Long adminId = currentAdminId(request);
        CompletableFuture.runAsync(() -> executeIssueTask(store.toLong(task.get("id")), store.toLong(log.get("templateId")), retryBody, targets, adminId));
        store.addOperLog(adminId, "优惠券管理", "RETRY_COUPON_ISSUE", request.getRequestURI(), Map.of("sourceTaskId", id), true, null);
        return ApiResponse.success("已发起失败重试", Map.of("taskId", task.get("id"), "batchNo", task.get("batchNo")));
    }

    @GetMapping("/users/search")
    public ApiResponse<List<Map<String, Object>>> searchUsers(@RequestParam(required = false) String keyword,
                                                              @RequestParam(defaultValue = "20") int limit) {
        int safeLimit = Math.min(Math.max(limit, 1), 100);
        List<Map<String, Object>> users = enrichUsers(store.listUsers()).stream()
            .filter(item -> !StringUtils.hasText(keyword)
                || store.containsText(item.get("id"), keyword)
                || store.containsText(item.get("userNo"), keyword)
                || store.containsText(item.get("nickname"), keyword)
                || store.containsText(item.get("phone"), keyword))
            .sorted(Comparator.comparing(item -> toSortString(item.get("createdTime")), Comparator.reverseOrder()))
            .limit(safeLimit)
            .map(this::toUserPreview)
            .toList();
        return ApiResponse.success(users);
    }

    private void deleteTemplateInternal(Map<String, Object> template, String mode, String requestUri, Long adminId) {
        Long id = store.toLong(template.get("id"));
        int issuedCount = couponRecordsByTemplateId(id).size();
        long usedCount = couponRecordsByTemplateId(id).stream().filter(item -> store.toInt(item.get("status")) == 1).count();
        if ("physical".equals(mode)) {
            if (issuedCount > 0 || usedCount > 0) throw new BizException("该优惠券已发放或已使用，禁止物理删除，请改用逻辑删除");
            store.deleteRecord("mkt_coupon_template", id);
        } else {
            template.put("deleted", 1);
            template.put("status", 0);
            template.put("updatedTime", LocalDateTime.now());
            store.updateRecord("mkt_coupon_template", id, template);
        }
        store.addOperLog(adminId, "优惠券管理", "DELETE_COUPON_TEMPLATE", requestUri, Map.of("id", id, "mode", mode), true, null);
    }

    private void validateTemplatePayload(Map<String, Object> body, Map<String, Object> existing) {
        String couponName = String.valueOf(defaultValue(body.get("couponName"), existing == null ? null : existing.get("couponName")));
        if (!StringUtils.hasText(couponName)) throw new BizException("优惠券名称不能为空");
        String couponType = String.valueOf(defaultValue(body.get("couponType"), existing == null ? null : existing.get("couponType")));
        if (!SUPPORTED_TYPES.contains(couponType)) throw new BizException("优惠券类型仅支持满减、折扣、免运费");
        if (toDouble(defaultValue(body.get("thresholdAmount"), existing == null ? 0 : existing.get("thresholdAmount"))) < 0) throw new BizException("使用门槛不能小于 0");
        if (toInt(defaultValue(body.get("totalCount"), existing == null ? null : existing.get("totalCount"))) <= 0) throw new BizException("发放总量必须大于 0");
        if (toInt(defaultValue(body.get("perUserLimit"), existing == null ? 1 : existing.get("perUserLimit"))) <= 0) throw new BizException("每人限领数量必须大于 0");
        String validType = String.valueOf(defaultValue(body.get("validType"), existing == null ? "固定时间" : existing.get("validType")));
        if (!List.of("固定时间", "领券后天数").contains(validType)) throw new BizException("有效期类型仅支持固定时间或领券后天数");
        if ("固定时间".equals(validType)) {
            LocalDateTime start = parseDateTime(defaultValue(body.get("validStartTime"), existing == null ? null : existing.get("validStartTime")), false);
            LocalDateTime end = parseDateTime(defaultValue(body.get("validEndTime"), existing == null ? null : existing.get("validEndTime")), true);
            if (start == null || end == null) throw new BizException("固定时间优惠券必须填写生效开始时间和结束时间");
            if (end.isBefore(start)) throw new BizException("有效期结束时间不能早于开始时间");
        } else if (toInt(defaultValue(body.get("validDays"), existing == null ? null : existing.get("validDays"))) <= 0) {
            throw new BizException("领券后有效天数必须大于 0");
        }
        if ("折扣".equals(couponType)) {
            double rate = toDouble(defaultValue(body.get("discountRate"), existing == null ? null : existing.get("discountRate")));
            if (rate <= 0 || rate > 10) throw new BizException("折扣券折扣值需大于 0 且不高于 10 折");
        } else if (toDouble(defaultValue(body.get("discountAmount"), existing == null ? null : existing.get("discountAmount"))) <= 0) {
            throw new BizException("优惠面额必须大于 0");
        }
    }

    private void applyTemplatePayload(Map<String, Object> target, Map<String, Object> body, boolean creating) {
        target.put("couponName", normalizeText(defaultValue(body.get("couponName"), target.get("couponName"))));
        target.put("couponType", defaultValue(body.get("couponType"), target.get("couponType")));
        target.put("couponDesc", defaultValue(body.get("couponDesc"), target.get("couponDesc")));
        target.put("thresholdAmount", toDouble(defaultValue(body.get("thresholdAmount"), target.get("thresholdAmount"))));
        target.put("discountAmount", toDouble(defaultValue(body.get("discountAmount"), target.get("discountAmount"))));
        target.put("discountRate", nullableDouble(defaultValue(body.get("discountRate"), target.get("discountRate"))));
        target.put("maxDiscountAmount", nullableDouble(defaultValue(body.get("maxDiscountAmount"), target.get("maxDiscountAmount"))));
        target.put("totalCount", toInt(defaultValue(body.get("totalCount"), target.get("totalCount"))));
        target.put("perUserLimit", toInt(defaultValue(body.get("perUserLimit"), target.get("perUserLimit") == null ? 1 : target.get("perUserLimit"))));
        target.put("validType", defaultValue(body.get("validType"), target.get("validType") == null ? "固定时间" : target.get("validType")));
        target.put("validStartTime", parseDateTime(defaultValue(body.get("validStartTime"), target.get("validStartTime")), false));
        target.put("validEndTime", parseDateTime(defaultValue(body.get("validEndTime"), target.get("validEndTime")), true));
        target.put("validDays", nullableInt(defaultValue(body.get("validDays"), target.get("validDays"))));
        target.put("serviceScopeJson", serializeJson(defaultValue(body.get("serviceScopeJson"), target.get("serviceScopeJson"))));
        target.put("applicableRangeType", defaultValue(body.get("applicableRangeType"), target.get("applicableRangeType") == null ? "ALL" : target.get("applicableRangeType")));
        target.put("applicableRangeJson", serializeJson(defaultValue(body.get("applicableRangeJson"), target.get("applicableRangeJson"))));
        target.put("status", toInt(defaultValue(body.get("status"), target.get("status") == null ? 1 : target.get("status"))));
        target.put("updatedTime", LocalDateTime.now());
        if (creating) {
            target.put("receivedCount", 0);
            target.put("usedCount", 0);
            target.put("createdTime", LocalDateTime.now());
            target.put("deleted", 0);
        }
    }    private void assertUniqueCouponName(Object couponName, Long excludeId) {
        String normalized = normalizeText(couponName);
        boolean duplicate = store.listCouponTemplates().stream()
            .filter(item -> store.toInt(item.get("deleted")) != 1)
            .filter(item -> !Objects.equals(store.toLong(item.get("id")), excludeId))
            .anyMatch(item -> Objects.equals(normalizeText(item.get("couponName")), normalized));
        if (duplicate) throw new BizException("优惠券名称已存在，请更换后重试");
    }

    private Map<String, Object> enrichTemplateSummary(Map<String, Object> source) {
        Map<String, Object> result = store.cloneRecord(source);
        Long templateId = store.toLong(result.get("id"));
        List<Map<String, Object>> userCoupons = couponRecordsByTemplateId(templateId);
        int receivedCount = userCoupons.size();
        int usedCount = (int) userCoupons.stream().filter(item -> store.toInt(item.get("status")) == 1).count();
        int totalCount = toInt(result.get("totalCount"));
        result.put("receivedCount", receivedCount);
        result.put("usedCount", usedCount);
        result.put("stockCount", Math.max(totalCount - receivedCount, 0));
        result.put("statusCode", resolveTemplateStatusCode(result));
        result.put("statusText", resolveTemplateStatusText(String.valueOf(result.get("statusCode"))));
        result.put("issueRate", totalCount <= 0 ? 0D : round(receivedCount * 100D / totalCount));
        result.put("useRate", receivedCount <= 0 ? 0D : round(usedCount * 100D / receivedCount));
        return result;
    }

    private String resolveTemplateStatusCode(Map<String, Object> template) {
        if (store.toInt(template.get("deleted")) == 1) return "DELETED";
        LocalDateTime validEnd = parseDateTime(template.get("validEndTime"), true);
        if ("固定时间".equals(String.valueOf(template.get("validType"))) && validEnd != null && validEnd.isBefore(LocalDateTime.now())) return "EXPIRED";
        return store.toInt(template.get("status")) == 1 ? "ENABLED" : "DISABLED";
    }

    private String resolveTemplateStatusText(String statusCode) {
        return switch (statusCode) {
            case "ENABLED" -> "进行中";
            case "DISABLED" -> "已停用";
            case "EXPIRED" -> "已过期";
            case "DELETED" -> "已删除";
            default -> "未知";
        };
    }

    private boolean matchTemplateKeyword(Map<String, Object> item, String keyword) {
        return !StringUtils.hasText(keyword)
            || store.containsText(item.get("id"), keyword)
            || store.containsText(item.get("couponName"), keyword)
            || store.containsText(item.get("couponDesc"), keyword);
    }

    private boolean matchValidRange(Map<String, Object> item, LocalDateTime filterStart, LocalDateTime filterEnd) {
        if (filterStart == null && filterEnd == null) return true;
        if (!Objects.equals(item.get("validType"), "固定时间")) return true;
        LocalDateTime start = parseDateTime(item.get("validStartTime"), false);
        LocalDateTime end = parseDateTime(item.get("validEndTime"), true);
        if (start == null || end == null) return false;
        if (filterStart != null && end.isBefore(filterStart)) return false;
        return filterEnd == null || !start.isAfter(filterEnd);
    }

    private void sortTemplates(List<Map<String, Object>> records, String sortProp, String sortOrder) {
        String prop = StringUtils.hasText(sortProp) ? sortProp : "createdTime";
        records.sort((left, right) -> compareValues(left.get(prop), right.get(prop), Objects.equals(sortOrder, "descending")));
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private int compareValues(Object left, Object right, boolean desc) {
        Comparable leftValue = comparableValue(left);
        Comparable rightValue = comparableValue(right);
        if (leftValue == null && rightValue == null) return 0;
        if (leftValue == null) return desc ? 1 : -1;
        if (rightValue == null) return desc ? -1 : 1;
        return desc ? rightValue.compareTo(leftValue) : leftValue.compareTo(rightValue);
    }

    private Comparable comparableValue(Object value) {
        if (value == null) return null;
        if (value instanceof Number number) return number.doubleValue();
        LocalDateTime time = parseDateTime(value, false);
        return time != null ? time : String.valueOf(value);
    }

    private int availableStock(Map<String, Object> template) {
        return Math.max(toInt(template.get("totalCount")) - couponRecordsByTemplateId(store.toLong(template.get("id"))).size(), 0);
    }

    private List<Map<String, Object>> couponRecordsByTemplateId(Long templateId) {
        return store.listUserCoupons().stream().filter(item -> Objects.equals(store.toLong(item.get("couponTemplateId")), templateId)).toList();
    }

    private Map<String, Object> buildStatistics(Map<String, Object> template) {
        return Map.of("totalCount", toInt(template.get("totalCount")), "stockCount", toInt(template.get("stockCount")), "receivedCount", toInt(template.get("receivedCount")), "usedCount", toInt(template.get("usedCount")), "issueRate", template.get("issueRate"), "useRate", template.get("useRate"));
    }

    private Map<String, Object> createIssueTask(Long templateId, Map<String, Object> body, List<Map<String, Object>> targets, HttpServletRequest request) {
        Map<String, Object> task = new LinkedHashMap<>();
        Map<String, Object> template = store.getById("mkt_coupon_template", templateId, "优惠券模板");
        task.put("templateId", templateId);
        task.put("batchNo", store.nextCode("ISSUE"));
        task.put("issueMode", normalizeIssueMode(body.get("issueMode")));
        task.put("taskStatus", "PENDING");
        task.put("targetCount", targets.size());
        task.put("successCount", 0);
        task.put("failCount", 0);
        task.put("progressPercent", 0);
        task.put("stockBefore", availableStock(template));
        task.put("stockAfter", availableStock(template));
        task.put("filtersJson", serializeJson(body));
        task.put("targetUserIdsJson", serializeJson(targets.stream().map(item -> store.toLong(item.get("id"))).toList()));
        task.put("notifyChannelsJson", serializeJson(defaultValue(body.get("notifyChannels"), List.of("站内信"))));
        task.put("failureDetailsJson", "[]");
        task.put("createdBy", currentAdminId(request));
        task.put("createdTime", LocalDateTime.now());
        task.put("updatedTime", LocalDateTime.now());
        return store.insertRecord("mkt_coupon_issue_log", task);
    }

    private void executeIssueTask(Long taskId, Long templateId, Map<String, Object> body, List<Map<String, Object>> targets, Long adminId) {
        Map<String, Object> task = store.getById("mkt_coupon_issue_log", taskId, "发放任务");
        updateIssueTask(task, Map.of("taskStatus", "PROCESSING", "progressPercent", 5, "updatedTime", LocalDateTime.now()));
        ReentrantLock lock = issueLocks.computeIfAbsent(templateId, key -> new ReentrantLock());
        lock.lock();
        try {
            Map<String, Object> template = store.getById("mkt_coupon_template", templateId, "优惠券模板");
            int stockBefore = availableStock(template);
            int successCount = 0;
            List<Map<String, Object>> failures = new ArrayList<>();
            int total = Math.max(targets.size(), 1);
            for (int index = 0; index < targets.size(); index++) {
                Map<String, Object> user = targets.get(index);
                String failReason = validateIssueUser(template, user, successCount);
                if (failReason == null) {
                    createUserCoupon(template, user);
                    sendIssueMessage(template, user, String.valueOf(task.get("batchNo")));
                    successCount++;
                } else {
                    failures.add(Map.of("userId", store.toLong(user.get("id")), "nickname", String.valueOf(defaultValue(user.get("nickname"), "用户")), "phone", String.valueOf(defaultValue(user.get("phone"), "-")), "reason", failReason));
                }
                int progress = Math.min(95, (int) Math.round((index + 1) * 90D / total) + 5);
                updateIssueTask(task, Map.of("successCount", successCount, "failCount", failures.size(), "progressPercent", progress, "updatedTime", LocalDateTime.now()));
            }
            Map<String, Object> latestTemplate = store.getById("mkt_coupon_template", templateId, "优惠券模板");
            latestTemplate.put("receivedCount", couponRecordsByTemplateId(templateId).size());
            latestTemplate.put("usedCount", couponRecordsByTemplateId(templateId).stream().filter(item -> store.toInt(item.get("status")) == 1).count());
            latestTemplate.put("updatedTime", LocalDateTime.now());
            store.updateRecord("mkt_coupon_template", templateId, latestTemplate);
            String finalStatus = failures.isEmpty() ? "SUCCESS" : (successCount > 0 ? "PARTIAL_SUCCESS" : "FAILED");
            updateIssueTask(task, Map.of("taskStatus", finalStatus, "successCount", successCount, "failCount", failures.size(), "progressPercent", 100, "stockBefore", stockBefore, "stockAfter", availableStock(latestTemplate), "failureDetailsJson", serializeJson(failures), "finishedTime", LocalDateTime.now(), "updatedTime", LocalDateTime.now()));
        } catch (Exception exception) {
            updateIssueTask(task, Map.of("taskStatus", "FAILED", "progressPercent", 100, "failCount", targets.size(), "failureDetailsJson", serializeJson(List.of(Map.of("reason", exception.getMessage(), "operatorId", adminId))), "finishedTime", LocalDateTime.now(), "updatedTime", LocalDateTime.now()));
        } finally {
            lock.unlock();
        }
    }

    private void updateIssueTask(Map<String, Object> task, Map<String, Object> changes) {
        changes.forEach(task::put);
        store.updateRecord("mkt_coupon_issue_log", store.toLong(task.get("id")), task);
    }

    private String validateIssueUser(Map<String, Object> template, Map<String, Object> user, int successCount) {
        if (store.toInt(user.get("status")) != 1) return "用户状态不可用";
        if (availableStock(template) - successCount <= 0) return "库存不足";
        Long userId = store.toLong(user.get("id"));
        int perUserLimit = toInt(defaultValue(template.get("perUserLimit"), 1));
        long receivedByUser = couponRecordsByTemplateId(store.toLong(template.get("id"))).stream().filter(item -> Objects.equals(store.toLong(item.get("userId")), userId)).count();
        return receivedByUser >= perUserLimit ? "已达到每人限领上限" : null;
    }

    private void createUserCoupon(Map<String, Object> template, Map<String, Object> user) {
        LocalDateTime now = LocalDateTime.now();
        store.insertRecord("mkt_user_coupon", store.record("couponTemplateId", template.get("id"), "userId", user.get("id"), "couponCode", store.nextCode("CPN"), "status", 0, "receiveTime", now, "expireTime", resolveExpireTime(template, now), "createdTime", now, "updatedTime", now));
    }

    private void sendIssueMessage(Map<String, Object> template, Map<String, Object> user, String batchNo) {
        store.insertRecord("sys_message", store.record("receiverUserId", user.get("id"), "receiverRole", "student", "messageType", "公告", "title", "优惠券到账通知", "content", "您已收到优惠券【" + template.get("couponName") + "】，发放批次号：" + batchNo, "bizId", template.get("id"), "bizType", "coupon_issue", "readStatus", 0, "createdTime", LocalDateTime.now()));
    }

    private LocalDateTime resolveExpireTime(Map<String, Object> template, LocalDateTime receiveTime) {
        if (Objects.equals(template.get("validType"), "领券后天数")) return receiveTime.plusDays(toInt(defaultValue(template.get("validDays"), 1)));
        LocalDateTime fixedEnd = parseDateTime(template.get("validEndTime"), true);
        return fixedEnd == null ? receiveTime.plusDays(7) : fixedEnd;
    }    private List<Map<String, Object>> resolveTargetUsers(Map<String, Object> body) {
        String issueMode = normalizeIssueMode(body.get("issueMode"));
        List<Map<String, Object>> users = enrichUsers(store.listUsers());
        List<Map<String, Object>> matched = switch (issueMode) {
            case "ALL_USERS" -> users;
            case "MEMBER_LEVEL" -> {
                Set<String> levels = new LinkedHashSet<>(toStringList(defaultValue(body.get("memberLevels"), body.get("memberLevel"))));
                yield users.stream().filter(item -> levels.contains(String.valueOf(item.get("memberLevel")))).toList();
            }
            case "REGISTER_TIME" -> {
                LocalDateTime start = parseDateTime(body.get("registerStart"), false);
                LocalDateTime end = parseDateTime(body.get("registerEnd"), true);
                yield users.stream().filter(item -> between(parseDateTime(item.get("createdTime"), false), start, end)).toList();
            }
            case "CONSUME_FREQUENCY" -> {
                Integer minOrderCount = nullableInt(body.get("minOrderCount"));
                Integer maxOrderCount = nullableInt(body.get("maxOrderCount"));
                yield users.stream().filter(item -> minOrderCount == null || toInt(item.get("orderCount")) >= minOrderCount).filter(item -> maxOrderCount == null || toInt(item.get("orderCount")) <= maxOrderCount).toList();
            }
            case "DESIGNATED_USERS" -> resolveDesignatedUsers(body, users);
            default -> users;
        };
        return matched.stream().filter(item -> store.toInt(item.get("status")) == 1).collect(Collectors.collectingAndThen(Collectors.toMap(item -> store.toLong(item.get("id")), item -> item, (left, right) -> left, LinkedHashMap::new), map -> new ArrayList<>(map.values())));
    }

    private List<Map<String, Object>> resolveDesignatedUsers(Map<String, Object> body, List<Map<String, Object>> users) {
        Set<Long> userIds = new LinkedHashSet<>(toLongList(body.get("userIds")));
        Set<String> identifiers = new LinkedHashSet<>(toStringList(body.get("identifiers")));
        return users.stream().filter(item -> userIds.contains(store.toLong(item.get("id"))) || identifiers.contains(String.valueOf(item.get("id"))) || identifiers.contains(String.valueOf(item.get("phone"))) || identifiers.contains(String.valueOf(item.get("userNo"))) || identifiers.contains(String.valueOf(item.get("nickname")))).toList();
    }

    private List<Map<String, Object>> resolveUsersByIds(List<Long> userIds) {
        Set<Long> idSet = new LinkedHashSet<>(userIds);
        return enrichUsers(store.listUsers()).stream().filter(item -> idSet.contains(store.toLong(item.get("id")))).toList();
    }

    private List<Map<String, Object>> enrichUsers(List<Map<String, Object>> users) {
        return users.stream().map(item -> {
            Map<String, Object> result = store.cloneRecord(item);
            long orderCount = store.listOrders().stream().filter(order -> Objects.equals(store.toLong(order.get("userId")), store.toLong(item.get("id")))).count();
            result.put("orderCount", orderCount);
            result.put("memberLevel", resolveMemberLevel(orderCount));
            return result;
        }).toList();
    }

    private String resolveMemberLevel(long orderCount) {
        if (orderCount >= 10) return "PLATINUM";
        if (orderCount >= 5) return "GOLD";
        if (orderCount >= 2) return "SILVER";
        return "NEW";
    }

    private Map<String, Object> toUserPreview(Map<String, Object> item) {
        return Map.of("id", item.get("id"), "userNo", defaultValue(item.get("userNo"), "-"), "nickname", defaultValue(item.get("nickname"), "微信用户"), "phone", defaultValue(item.get("phone"), "-"), "memberLevel", defaultValue(item.get("memberLevel"), "NEW"), "orderCount", defaultValue(item.get("orderCount"), 0));
    }

    private Map<String, Object> enrichIssueLog(Map<String, Object> source) {
        Map<String, Object> result = store.cloneRecord(source);
        Long templateId = store.toLong(result.get("templateId"));
        Map<String, Object> template = store.listCouponTemplates().stream().filter(item -> Objects.equals(store.toLong(item.get("id")), templateId)).findFirst().orElse(null);
        result.put("templateName", template == null ? "-" : template.get("couponName"));
        result.put("issueModeLabel", ISSUE_MODE_LABELS.getOrDefault(String.valueOf(result.get("issueMode")), "指定用户"));
        result.put("failureDetails", parseObjectList(result.get("failureDetailsJson")));
        result.put("targetUserIds", toLongList(parseObject(result.get("targetUserIdsJson"))));
        result.put("notifyChannels", parseStringList(result.get("notifyChannelsJson")));
        result.put("filters", parseObjectMap(result.get("filtersJson")));
        return result;
    }

    private Map<String, Object> enrichUserCouponRow(Map<String, Object> item) {
        Map<String, Object> result = store.cloneRecord(item);
        Map<String, Object> user = store.listUsers().stream().filter(row -> Objects.equals(store.toLong(row.get("id")), store.toLong(item.get("userId")))).findFirst().orElse(null);
        Map<String, Object> order = store.listOrders().stream().filter(row -> Objects.equals(store.toLong(row.get("id")), store.toLong(item.get("orderId")))).findFirst().orElse(null);
        result.put("nickname", user == null ? "-" : defaultValue(user.get("nickname"), "微信用户"));
        result.put("phone", user == null ? "-" : defaultValue(user.get("phone"), "-"));
        result.put("orderNo", order == null ? "-" : defaultValue(order.get("orderNo"), "-"));
        result.put("statusText", switch (store.toInt(item.get("status"))) { case 0 -> "未使用"; case 1 -> "已使用"; case 2 -> "已过期"; default -> "未知"; });
        return result;
    }

    private boolean between(LocalDateTime value, LocalDateTime start, LocalDateTime end) {
        if (value == null) return false;
        if (start != null && value.isBefore(start)) return false;
        return end == null || !value.isAfter(end);
    }

    private String normalizeIssueMode(Object value) {
        String normalized = StringUtils.hasText(String.valueOf(value)) ? String.valueOf(value).trim().toUpperCase(Locale.ROOT) : "ALL_USERS";
        return ISSUE_MODE_LABELS.containsKey(normalized) ? normalized : "ALL_USERS";
    }

    private String normalizeDeleteMode(Object value) { return "physical".equalsIgnoreCase(String.valueOf(value)) ? "physical" : "logical"; }
    private String normalizeText(Object value) { return value == null ? null : String.valueOf(value).trim(); }
    private Object defaultValue(Object primary, Object fallback) { return primary == null ? fallback : primary; }
    private double toDouble(Object value) { return store.toDouble(value); }
    private Double nullableDouble(Object value) { return value == null || !StringUtils.hasText(String.valueOf(value)) ? null : store.toDouble(value); }
    private int toInt(Object value) { Integer parsed = store.toInt(value); return parsed == null ? 0 : parsed; }
    private Integer nullableInt(Object value) { return value == null || !StringUtils.hasText(String.valueOf(value)) ? null : store.toInt(value); }
    private double round(double value) { return Math.round(value * 100D) / 100D; }
    private String toSortString(Object value) { return value == null ? "" : String.valueOf(value); }

    private String serializeJson(Object value) {
        if (value == null) return null;
        if (value instanceof String text && StringUtils.hasText(text) && (text.startsWith("[") || text.startsWith("{"))) return text;
        try { return objectMapper.writeValueAsString(value); } catch (Exception exception) { return String.valueOf(value); }
    }

    private Object parseObject(Object rawValue) {
        if (rawValue == null) return null;
        if (!(rawValue instanceof String text)) return rawValue;
        if (!StringUtils.hasText(text)) return null;
        try { return objectMapper.readValue(text, Object.class); } catch (Exception exception) { return text; }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> parseObjectMap(Object rawValue) {
        Object parsed = parseObject(rawValue);
        return parsed instanceof Map<?, ?> map ? map.entrySet().stream().collect(Collectors.toMap(item -> String.valueOf(item.getKey()), Map.Entry::getValue, (left, right) -> left, LinkedHashMap::new)) : new LinkedHashMap<>();
    }

    private List<Map<String, Object>> parseObjectList(Object rawValue) {
        Object parsed = parseObject(rawValue);
        if (!(parsed instanceof List<?> list)) return Collections.emptyList();
        List<Map<String, Object>> result = new ArrayList<>();
        for (Object item : list) {
            if (item instanceof Map<?, ?> map) {
                Map<String, Object> row = new LinkedHashMap<>();
                map.forEach((key, value) -> row.put(String.valueOf(key), value));
                result.add(row);
            }
        }
        return result;
    }

    private List<String> parseStringList(Object rawValue) {
        Object parsed = parseObject(rawValue);
        if (parsed instanceof Collection<?> collection) return collection.stream().filter(Objects::nonNull).map(String::valueOf).toList();
        return StringUtils.hasText(String.valueOf(rawValue)) ? List.of(String.valueOf(rawValue)) : Collections.emptyList();
    }

    private List<Long> toLongList(Object value) {
        if (value == null) return Collections.emptyList();
        if (value instanceof Collection<?> collection) return collection.stream().filter(Objects::nonNull).map(store::toLong).filter(Objects::nonNull).distinct().toList();
        if (value instanceof String text && StringUtils.hasText(text)) return List.of(text.split("[,\\n\\r\\t| ]+")).stream().map(store::toLong).filter(Objects::nonNull).distinct().toList();
        Long parsed = store.toLong(value);
        return parsed == null ? Collections.emptyList() : List.of(parsed);
    }

    private List<String> toStringList(Object value) {
        if (value == null) return Collections.emptyList();
        if (value instanceof Collection<?> collection) return collection.stream().filter(Objects::nonNull).map(item -> String.valueOf(item).trim()).filter(StringUtils::hasText).distinct().toList();
        String text = String.valueOf(value);
        return StringUtils.hasText(text) ? List.of(text.split("[,\\n\\r\\t| ]+")) : Collections.emptyList();
    }

    private LocalDateTime parseDateTime(Object value, boolean endOfDay) {
        if (value == null) return null;
        if (value instanceof LocalDateTime time) return time;
        String text = String.valueOf(value).trim();
        if (!StringUtils.hasText(text)) return null;
        try { return LocalDateTime.parse(text.replace(" ", "T")); } catch (DateTimeParseException ignored) { }
        try {
            LocalDate date = LocalDate.parse(text);
            return endOfDay ? LocalDateTime.of(date, LocalTime.MAX) : LocalDateTime.of(date, LocalTime.MIN);
        } catch (DateTimeParseException ignored) {
            return store.toLocalDateTime(value);
        }
    }
}
