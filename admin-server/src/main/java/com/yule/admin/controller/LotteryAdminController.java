package com.yule.admin.controller;

import com.yule.admin.common.ApiResponse;
import com.yule.admin.common.BizException;
import com.yule.admin.service.PointLotteryService;
import com.yule.admin.store.InMemoryDataStore;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/lottery")
public class LotteryAdminController extends BaseAdminController {

    private final InMemoryDataStore store;
    private final PointLotteryService pointLotteryService;

    public LotteryAdminController(InMemoryDataStore store, PointLotteryService pointLotteryService) {
        this.store = store;
        this.pointLotteryService = pointLotteryService;
    }

    @GetMapping("/activities")
    public ApiResponse<List<Map<String, Object>>> activities(HttpServletRequest request,
                                                             @RequestParam(required = false) String keyword,
                                                             @RequestParam(required = false) Integer status,
                                                             @RequestParam(required = false) Long schoolId,
                                                             @RequestParam(required = false) Long campusId) {
        Long scopeSchoolId = isSuperAdmin(request) ? schoolId : currentSchoolId(request);
        return ApiResponse.success(store.listLotteryActivities().stream()
            .filter(this::active)
            .filter(item -> scopeSchoolId == null || Objects.equals(store.toLong(item.get("schoolId")), scopeSchoolId))
            .filter(item -> campusId == null || Objects.equals(store.toLong(item.get("campusId")), campusId))
            .filter(item -> status == null || Objects.equals(store.toInt(item.get("status")), status))
            .filter(item -> store.containsText(item.get("activityName"), keyword) || store.containsText(item.get("activityCode"), keyword))
            .sorted(Comparator.comparing(item -> sortTime(item.get("createdTime")), Comparator.reverseOrder()))
            .map(this::activityRow)
            .toList());
    }

    @PostMapping("/activities")
    public ApiResponse<Map<String, Object>> createActivity(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        String activityName = requiredText(body, "activityName");
        Long schoolId = resolveSchoolIdForWrite(request, body.get("schoolId"));
        Long campusId = store.toLong(body.get("campusId"));
        if (campusId != null && !store.campusBelongsSchool(campusId, schoolId)) {
            throw new BizException("校区不属于目标学校");
        }
        LocalDateTime startTime = parseDateTime(body.get("startTime"), LocalDateTime.now());
        LocalDateTime endTime = parseDateTime(body.get("endTime"), LocalDateTime.now().plusDays(30));
        if (!endTime.isAfter(startTime)) {
            throw new BizException("结束时间必须晚于开始时间");
        }
        Map<String, Object> created = store.insertRecord("mkt_lottery_activity", store.record(
            "activityCode", body.getOrDefault("activityCode", store.nextCode("ACT")),
            "activityName", activityName,
            "schoolId", schoolId,
            "campusId", campusId,
            "costPoints", body.getOrDefault("costPoints", 10),
            "dailyLimitPerUser", body.getOrDefault("dailyLimitPerUser", 20),
            "totalLimitPerUser", body.getOrDefault("totalLimitPerUser", 0),
            "status", body.getOrDefault("status", 1),
            "startTime", startTime,
            "endTime", endTime,
            "ruleJson", body.get("ruleJson"),
            "createdBy", currentAdminId(request),
            "updatedBy", currentAdminId(request),
            "createdTime", LocalDateTime.now(),
            "updatedTime", LocalDateTime.now(),
            "deleted", 0
        ));
        store.addOperLog(currentAdminId(request), "积分抽奖", "CREATE_ACTIVITY", request.getRequestURI(), body, true, null);
        return ApiResponse.success(activityRow(created));
    }

    @PutMapping("/activities/{id}")
    public ApiResponse<Map<String, Object>> updateActivity(@PathVariable Long id,
                                                           @RequestBody Map<String, Object> body,
                                                           HttpServletRequest request) {
        Map<String, Object> activity = store.getById("mkt_lottery_activity", id, "抽奖活动");
        requireSchoolScope(request, store.toLong(activity.get("schoolId")), "无权修改其他学校活动");
        Long schoolId = store.toLong(activity.get("schoolId"));
        if (isSuperAdmin(request) && body.containsKey("schoolId")) {
            schoolId = store.toLong(body.get("schoolId"));
            if (schoolId == null) {
                throw new BizException("学校不能为空");
            }
        }
        if (body.containsKey("campusId")) {
            Long campusId = store.toLong(body.get("campusId"));
            if (campusId != null && !store.campusBelongsSchool(campusId, schoolId)) {
                throw new BizException("校区不属于目标学校");
            }
        }
        if (body.containsKey("startTime") || body.containsKey("endTime")) {
            LocalDateTime startTime = parseDateTime(body.containsKey("startTime") ? body.get("startTime") : activity.get("startTime"), LocalDateTime.now());
            LocalDateTime endTime = parseDateTime(body.containsKey("endTime") ? body.get("endTime") : activity.get("endTime"), LocalDateTime.now().plusDays(30));
            if (!endTime.isAfter(startTime)) {
                throw new BizException("结束时间必须晚于开始时间");
            }
        }
        body.forEach((key, value) -> {
            if (!"id".equals(key) && !"createdTime".equals(key)) {
                activity.put(key, value);
            }
        });
        activity.put("schoolId", schoolId);
        activity.put("updatedBy", currentAdminId(request));
        activity.put("updatedTime", LocalDateTime.now());
        store.updateRecord("mkt_lottery_activity", id, activity);
        store.addOperLog(currentAdminId(request), "积分抽奖", "UPDATE_ACTIVITY", request.getRequestURI(), body, true, null);
        return ApiResponse.success(activityRow(activity));
    }

    @DeleteMapping("/activities/{id}")
    public ApiResponse<Void> deleteActivity(@PathVariable Long id, HttpServletRequest request) {
        Map<String, Object> activity = store.getById("mkt_lottery_activity", id, "抽奖活动");
        requireSchoolScope(request, store.toLong(activity.get("schoolId")), "无权删除其他学校活动");
        store.deleteRecord("mkt_lottery_activity", id);
        store.addOperLog(currentAdminId(request), "积分抽奖", "DELETE_ACTIVITY", request.getRequestURI(), id, true, null);
        return ApiResponse.success(null);
    }

    @GetMapping("/prizes")
    public ApiResponse<List<Map<String, Object>>> prizes(HttpServletRequest request, @RequestParam Long activityId) {
        Map<String, Object> activity = store.getById("mkt_lottery_activity", activityId, "抽奖活动");
        requireSchoolScope(request, store.toLong(activity.get("schoolId")), "无权查看该活动奖品");
        return ApiResponse.success(store.listLotteryPrizes().stream()
            .filter(this::active)
            .filter(item -> Objects.equals(store.toLong(item.get("activityId")), activityId))
            .sorted((left, right) -> Integer.compare(store.toInt(left.get("sortNo")), store.toInt(right.get("sortNo"))))
            .map(this::prizeRow)
            .toList());
    }

    @PostMapping("/prizes")
    public ApiResponse<Map<String, Object>> createPrize(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        Long activityId = store.toLong(body.get("activityId"));
        Map<String, Object> activity = store.getById("mkt_lottery_activity", activityId, "抽奖活动");
        requireSchoolScope(request, store.toLong(activity.get("schoolId")), "无权在该活动下创建奖品");
        String prizeName = requiredText(body, "prizeName");
        String prizeType = requiredText(body, "prizeType").toUpperCase();
        if (!List.of("COUPON", "POINTS", "NONE").contains(prizeType)) {
            throw new BizException("奖品类型仅支持 COUPON / POINTS / NONE");
        }
        if ("COUPON".equals(prizeType) && store.toLong(body.get("couponTemplateId")) == null) {
            throw new BizException("优惠券奖品必须选择优惠券模板");
        }
        int totalStock = Math.max(0, store.toInt(body.getOrDefault("totalStock", 0)));
        int remainStock = body.get("remainStock") == null ? totalStock : Math.max(0, store.toInt(body.get("remainStock")));
        Map<String, Object> created = store.insertRecord("mkt_lottery_prize", store.record(
            "activityId", activityId,
            "prizeName", prizeName,
            "prizeType", prizeType,
            "prizeValue", body.getOrDefault("prizeValue", 0),
            "couponTemplateId", body.get("couponTemplateId"),
            "weight", Math.max(1, store.toInt(body.getOrDefault("weight", 1))),
            "totalStock", totalStock,
            "remainStock", remainStock,
            "status", body.getOrDefault("status", 1),
            "sortNo", body.getOrDefault("sortNo", 0),
            "createdTime", LocalDateTime.now(),
            "updatedTime", LocalDateTime.now(),
            "deleted", 0
        ));
        store.addOperLog(currentAdminId(request), "积分抽奖", "CREATE_PRIZE", request.getRequestURI(), body, true, null);
        return ApiResponse.success(prizeRow(created));
    }

    @PutMapping("/prizes/{id}")
    public ApiResponse<Map<String, Object>> updatePrize(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        Map<String, Object> prize = store.getById("mkt_lottery_prize", id, "抽奖奖品");
        Map<String, Object> activity = store.getById("mkt_lottery_activity", store.toLong(prize.get("activityId")), "抽奖活动");
        requireSchoolScope(request, store.toLong(activity.get("schoolId")), "无权修改该奖品");
        body.forEach((key, value) -> {
            if (!"id".equals(key) && !"createdTime".equals(key)) {
                prize.put(key, value);
            }
        });
        int totalStock = Math.max(0, store.toInt(prize.get("totalStock")));
        int remainStock = Math.max(0, store.toInt(prize.get("remainStock")));
        prize.put("remainStock", Math.min(totalStock, remainStock));
        prize.put("updatedTime", LocalDateTime.now());
        store.updateRecord("mkt_lottery_prize", id, prize);
        store.addOperLog(currentAdminId(request), "积分抽奖", "UPDATE_PRIZE", request.getRequestURI(), body, true, null);
        return ApiResponse.success(prizeRow(prize));
    }

    @DeleteMapping("/prizes/{id}")
    public ApiResponse<Void> deletePrize(@PathVariable Long id, HttpServletRequest request) {
        Map<String, Object> prize = store.getById("mkt_lottery_prize", id, "抽奖奖品");
        Map<String, Object> activity = store.getById("mkt_lottery_activity", store.toLong(prize.get("activityId")), "抽奖活动");
        requireSchoolScope(request, store.toLong(activity.get("schoolId")), "无权删除该奖品");
        store.deleteRecord("mkt_lottery_prize", id);
        store.addOperLog(currentAdminId(request), "积分抽奖", "DELETE_PRIZE", request.getRequestURI(), id, true, null);
        return ApiResponse.success(null);
    }

    @GetMapping("/draw-records")
    public ApiResponse<List<Map<String, Object>>> drawRecords(HttpServletRequest request,
                                                              @RequestParam(required = false) Long activityId,
                                                              @RequestParam(required = false) Long userId) {
        Long scopeSchoolId = isSuperAdmin(request) ? null : currentSchoolId(request);
        return ApiResponse.success(store.listLotteryDrawRecords().stream()
            .filter(item -> activityId == null || Objects.equals(store.toLong(item.get("activityId")), activityId))
            .filter(item -> userId == null || Objects.equals(store.toLong(item.get("userId")), userId))
            .filter(item -> scopeSchoolId == null || Objects.equals(store.toLong(item.get("schoolId")), scopeSchoolId))
            .sorted(Comparator.comparing(item -> sortTime(item.get("createdTime")), Comparator.reverseOrder()))
            .map(this::drawRecordRow)
            .toList());
    }

    @GetMapping("/point-ledgers")
    public ApiResponse<List<Map<String, Object>>> pointLedgers(HttpServletRequest request,
                                                               @RequestParam(required = false) Long userId,
                                                               @RequestParam(required = false) String bizType) {
        Long scopeSchoolId = isSuperAdmin(request) ? null : currentSchoolId(request);
        return ApiResponse.success(store.listPointLedgers().stream()
            .filter(item -> userId == null || Objects.equals(store.toLong(item.get("userId")), userId))
            .filter(item -> bizType == null || bizType.isBlank() || Objects.equals(String.valueOf(item.get("bizType")), bizType))
            .filter(item -> scopeSchoolId == null || Objects.equals(store.toLong(item.get("schoolId")), scopeSchoolId))
            .sorted(Comparator.comparing(item -> sortTime(item.get("createdTime")), Comparator.reverseOrder()))
            .map(this::pointLedgerRow)
            .toList());
    }

    @PostMapping("/points/manual-adjust")
    public ApiResponse<Map<String, Object>> manualAdjust(@RequestBody ManualAdjustRequest body, HttpServletRequest request) {
        if (body == null || body.userId() == null) {
            throw new BizException("用户不能为空");
        }
        if (body.pointsDelta() == null || body.pointsDelta() == 0) {
            throw new BizException("积分调整值不能为0");
        }
        Map<String, Object> user = store.getById("usr_user", body.userId(), "用户");
        Long campusId = store.toLong(user.get("campusId"));
        Long schoolId = store.schoolIdByCampusId(campusId);
        if (schoolId == null || campusId == null) {
            throw new BizException("用户尚未绑定学校和校区");
        }
        requireSchoolScope(request, schoolId, "无权调整其他学校用户积分");
        Map<String, Object> ledger = pointLotteryService.adjustPoints(
            body.userId(),
            schoolId,
            campusId,
            body.pointsDelta(),
            "ADMIN_ADJUST",
            store.nextCode("ADJ"),
            body.remark() == null || body.remark().isBlank() ? "后台手工调分" : body.remark()
        );
        store.addOperLog(currentAdminId(request), "积分抽奖", "MANUAL_ADJUST_POINTS", request.getRequestURI(), body, true, null);
        return ApiResponse.success(pointLedgerRow(ledger));
    }

    @GetMapping("/rules")
    public ApiResponse<Map<String, Object>> rules() {
        return ApiResponse.success(Map.of(
            "orderFinishPoints", pointLotteryService.intRule("point.order.finish", 10),
            "orderPayPoints", pointLotteryService.intRule("point.order.pay", 0),
            "dailySignPoints", pointLotteryService.intRule("point.signin.daily", pointLotteryService.intRule("point.login.daily", 0))
        ));
    }

    @PutMapping("/rules")
    public ApiResponse<Map<String, Object>> updateRules(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        int orderFinishPoints = Math.max(0, store.toInt(body.getOrDefault("orderFinishPoints", 10)));
        int orderPayPoints = Math.max(0, store.toInt(body.getOrDefault("orderPayPoints", 0)));
        Object signValue = body.containsKey("dailySignPoints")
            ? body.get("dailySignPoints")
            : body.getOrDefault("dailyLoginPoints", 0);
        int dailySignPoints = Math.max(0, store.toInt(signValue));
        pointLotteryService.upsertIntRule("point.order.finish", orderFinishPoints, "订单完成奖励积分", "用户确认完成订单时发放");
        pointLotteryService.upsertIntRule("point.order.pay", orderPayPoints, "订单支付奖励积分", "用户支付订单时发放");
        pointLotteryService.upsertIntRule("point.signin.daily", dailySignPoints, "每日签到奖励积分", "用户每日签到时发放");
        pointLotteryService.upsertIntRule("point.login.daily", dailySignPoints, "每日签到奖励积分（兼容）", "兼容旧版本参数");
        store.addOperLog(currentAdminId(request), "积分抽奖", "UPDATE_POINT_RULES", request.getRequestURI(), body, true, null);
        return rules();
    }

    private Long resolveSchoolIdForWrite(HttpServletRequest request, Object schoolValue) {
        if (isSuperAdmin(request)) {
            Long schoolId = store.toLong(schoolValue);
            if (schoolId == null) {
                throw new BizException("学校不能为空");
            }
            return schoolId;
        }
        Long schoolId = currentSchoolId(request);
        if (schoolId == null) {
            throw new BizException("当前管理员未绑定学校");
        }
        return schoolId;
    }

    private String requiredText(Map<String, Object> body, String field) {
        Object value = body.get(field);
        if (value == null || String.valueOf(value).isBlank()) {
            throw new BizException(field + "不能为空");
        }
        return String.valueOf(value).trim();
    }

    private LocalDateTime parseDateTime(Object value, LocalDateTime defaultValue) {
        if (value == null || String.valueOf(value).isBlank()) {
            return defaultValue;
        }
        return store.toLocalDateTime(value);
    }

    private boolean active(Map<String, Object> item) {
        Integer status = store.toInt(item.get("status"));
        Integer deleted = store.toInt(item.get("deleted"));
        return (status == null || status == 1) && (deleted == null || deleted == 0);
    }

    private LocalDateTime sortTime(Object value) {
        LocalDateTime time = store.toLocalDateTime(value);
        return time == null ? LocalDateTime.MIN : time;
    }

    private Map<String, Object> activityRow(Map<String, Object> source) {
        Map<String, Object> row = new LinkedHashMap<>(source);
        Long schoolId = store.toLong(source.get("schoolId"));
        Long campusId = store.toLong(source.get("campusId"));
        Map<String, Object> school = store.schoolById(schoolId);
        Map<String, Object> campus = campusId == null ? null : store.listCampuses().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("id")), campusId))
            .findFirst()
            .orElse(null);
        row.put("schoolName", school == null ? null : school.get("schoolName"));
        row.put("campusName", campus == null ? "全校区" : campus.get("campusName"));
        long prizeCount = store.listLotteryPrizes().stream()
            .filter(this::active)
            .filter(item -> Objects.equals(store.toLong(item.get("activityId")), store.toLong(source.get("id"))))
            .count();
        int remainStock = store.listLotteryPrizes().stream()
            .filter(this::active)
            .filter(item -> Objects.equals(store.toLong(item.get("activityId")), store.toLong(source.get("id"))))
            .mapToInt(item -> Math.max(store.toInt(item.get("remainStock")), 0))
            .sum();
        row.put("prizeCount", prizeCount);
        row.put("remainStock", remainStock);
        return row;
    }

    private Map<String, Object> prizeRow(Map<String, Object> source) {
        Map<String, Object> row = new LinkedHashMap<>(source);
        Long templateId = store.toLong(source.get("couponTemplateId"));
        if (templateId != null) {
            Map<String, Object> template = store.listCouponTemplates().stream()
                .filter(item -> Objects.equals(store.toLong(item.get("id")), templateId))
                .findFirst()
                .orElse(null);
            row.put("couponTemplateName", template == null ? null : template.get("couponName"));
        }
        return row;
    }

    private Map<String, Object> drawRecordRow(Map<String, Object> source) {
        Map<String, Object> row = new LinkedHashMap<>(source);
        Map<String, Object> user = store.listUsers().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("id")), store.toLong(source.get("userId"))))
            .findFirst()
            .orElse(null);
        Map<String, Object> activity = store.listLotteryActivities().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("id")), store.toLong(source.get("activityId"))))
            .findFirst()
            .orElse(null);
        row.put("userNickname", user == null ? null : user.get("nickname"));
        row.put("userPhone", user == null ? null : user.get("phone"));
        row.put("activityName", activity == null ? null : activity.get("activityName"));
        return row;
    }

    private Map<String, Object> pointLedgerRow(Map<String, Object> source) {
        Map<String, Object> row = new LinkedHashMap<>(source);
        Map<String, Object> user = store.listUsers().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("id")), store.toLong(source.get("userId"))))
            .findFirst()
            .orElse(null);
        row.put("userNickname", user == null ? null : user.get("nickname"));
        row.put("userPhone", user == null ? null : user.get("phone"));
        return row;
    }

    public record ManualAdjustRequest(Long userId, Integer pointsDelta, String remark) {
    }
}
