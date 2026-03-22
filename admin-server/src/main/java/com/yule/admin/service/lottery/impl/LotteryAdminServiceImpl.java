package com.yule.admin.service.lottery.impl;

import com.yule.admin.common.BizException;
import com.yule.admin.dto.lottery.admin.LotteryManualAdjustRequestDTO;
import com.yule.admin.mapper.common.LegacyStoreMapper;
import com.yule.admin.security.AdminSession;
import com.yule.admin.service.PointLotteryService;
import com.yule.admin.service.lottery.LotteryAdminService;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Service;

@Service
public class LotteryAdminServiceImpl implements LotteryAdminService {

    private final LegacyStoreMapper mapper;
    private final PointLotteryService pointLotteryService;

    public LotteryAdminServiceImpl(LegacyStoreMapper mapper, PointLotteryService pointLotteryService) {
        this.mapper = mapper;
        this.pointLotteryService = pointLotteryService;
    }

    @Override
    public List<Map<String, Object>> activities(AdminSession session, String keyword, Integer status, Long schoolId, Long campusId) {
        Long scopeSchoolId = session.superAdmin() ? schoolId : session.schoolId();
        return mapper.listLotteryActivities().stream()
            .filter(this::active)
            .filter(item -> scopeSchoolId == null || Objects.equals(mapper.toLong(item.get("schoolId")), scopeSchoolId))
            .filter(item -> campusId == null || Objects.equals(mapper.toLong(item.get("campusId")), campusId))
            .filter(item -> status == null || Objects.equals(mapper.toInt(item.get("status")), status))
            .filter(item -> mapper.containsText(item.get("activityName"), keyword) || mapper.containsText(item.get("activityCode"), keyword))
            .sorted(Comparator.comparing(item -> sortTime(item.get("createdTime")), Comparator.reverseOrder()))
            .map(this::activityRow)
            .toList();
    }

    @Override
    public Map<String, Object> createActivity(AdminSession session, Map<String, Object> body, String requestUri) {
        String activityName = requiredText(body, "activityName");
        Long schoolId = resolveSchoolIdForWrite(session, body.get("schoolId"));
        Long campusId = mapper.toLong(body.get("campusId"));
        if (campusId != null && !mapper.campusBelongsSchool(campusId, schoolId)) {
            throw new BizException("校区不属于目标学校");
        }
        LocalDateTime startTime = parseDateTime(body.get("startTime"), LocalDateTime.now());
        LocalDateTime endTime = parseDateTime(body.get("endTime"), LocalDateTime.now().plusDays(30));
        if (!endTime.isAfter(startTime)) {
            throw new BizException("结束时间必须晚于开始时间");
        }
        Map<String, Object> created = mapper.insertRecord("mkt_lottery_activity", mapper.record(
            "activityCode", body.getOrDefault("activityCode", mapper.nextCode("ACT")),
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
            "createdBy", session.adminId(),
            "updatedBy", session.adminId(),
            "createdTime", LocalDateTime.now(),
            "updatedTime", LocalDateTime.now(),
            "deleted", 0
        ));
        mapper.addOperLog(session.adminId(), "积分抽奖", "CREATE_ACTIVITY", requestUri, body);
        return activityRow(created);
    }

    @Override
    public Map<String, Object> updateActivity(AdminSession session, Long id, Map<String, Object> body, String requestUri) {
        Map<String, Object> activity = mapper.getById("mkt_lottery_activity", id, "抽奖活动");
        requireSchoolScope(session, mapper.toLong(activity.get("schoolId")), "无权修改其他学校活动");
        Long schoolId = mapper.toLong(activity.get("schoolId"));
        if (session.superAdmin() && body.containsKey("schoolId")) {
            schoolId = mapper.toLong(body.get("schoolId"));
            if (schoolId == null) {
                throw new BizException("学校不能为空");
            }
        }
        if (body.containsKey("campusId")) {
            Long campusId = mapper.toLong(body.get("campusId"));
            if (campusId != null && !mapper.campusBelongsSchool(campusId, schoolId)) {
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
        activity.put("updatedBy", session.adminId());
        activity.put("updatedTime", LocalDateTime.now());
        mapper.updateRecord("mkt_lottery_activity", id, activity);
        mapper.addOperLog(session.adminId(), "积分抽奖", "UPDATE_ACTIVITY", requestUri, body);
        return activityRow(activity);
    }

    @Override
    public void deleteActivity(AdminSession session, Long id, String requestUri) {
        Map<String, Object> activity = mapper.getById("mkt_lottery_activity", id, "抽奖活动");
        requireSchoolScope(session, mapper.toLong(activity.get("schoolId")), "无权删除其他学校活动");
        mapper.deleteRecord("mkt_lottery_activity", id);
        mapper.addOperLog(session.adminId(), "积分抽奖", "DELETE_ACTIVITY", requestUri, id);
    }

    @Override
    public List<Map<String, Object>> prizes(AdminSession session, Long activityId) {
        Map<String, Object> activity = mapper.getById("mkt_lottery_activity", activityId, "抽奖活动");
        requireSchoolScope(session, mapper.toLong(activity.get("schoolId")), "无权查看该活动奖品");
        return mapper.listLotteryPrizes().stream()
            .filter(this::active)
            .filter(item -> Objects.equals(mapper.toLong(item.get("activityId")), activityId))
            .sorted((left, right) -> Integer.compare(mapper.toInt(left.get("sortNo")), mapper.toInt(right.get("sortNo"))))
            .map(this::prizeRow)
            .toList();
    }

    @Override
    public Map<String, Object> createPrize(AdminSession session, Map<String, Object> body, String requestUri) {
        Long activityId = mapper.toLong(body.get("activityId"));
        Map<String, Object> activity = mapper.getById("mkt_lottery_activity", activityId, "抽奖活动");
        requireSchoolScope(session, mapper.toLong(activity.get("schoolId")), "无权在该活动下创建奖品");
        String prizeName = requiredText(body, "prizeName");
        String prizeType = requiredText(body, "prizeType").toUpperCase();
        if (!List.of("COUPON", "POINTS", "NONE").contains(prizeType)) {
            throw new BizException("奖品类型仅支持 COUPON / POINTS / NONE");
        }
        if ("COUPON".equals(prizeType) && mapper.toLong(body.get("couponTemplateId")) == null) {
            throw new BizException("优惠券奖品必须选择优惠券模板");
        }
        int totalStock = Math.max(0, mapper.toInt(body.getOrDefault("totalStock", 0)));
        int remainStock = body.get("remainStock") == null ? totalStock : Math.max(0, mapper.toInt(body.get("remainStock")));
        Map<String, Object> created = mapper.insertRecord("mkt_lottery_prize", mapper.record(
            "activityId", activityId,
            "prizeName", prizeName,
            "prizeType", prizeType,
            "prizeValue", body.getOrDefault("prizeValue", 0),
            "couponTemplateId", body.get("couponTemplateId"),
            "weight", Math.max(1, mapper.toInt(body.getOrDefault("weight", 1))),
            "totalStock", totalStock,
            "remainStock", remainStock,
            "status", body.getOrDefault("status", 1),
            "sortNo", body.getOrDefault("sortNo", 0),
            "createdTime", LocalDateTime.now(),
            "updatedTime", LocalDateTime.now(),
            "deleted", 0
        ));
        mapper.addOperLog(session.adminId(), "积分抽奖", "CREATE_PRIZE", requestUri, body);
        return prizeRow(created);
    }

    @Override
    public Map<String, Object> updatePrize(AdminSession session, Long id, Map<String, Object> body, String requestUri) {
        Map<String, Object> prize = mapper.getById("mkt_lottery_prize", id, "抽奖奖品");
        Map<String, Object> activity = mapper.getById("mkt_lottery_activity", mapper.toLong(prize.get("activityId")), "抽奖活动");
        requireSchoolScope(session, mapper.toLong(activity.get("schoolId")), "无权修改该奖品");
        body.forEach((key, value) -> {
            if (!"id".equals(key) && !"createdTime".equals(key)) {
                prize.put(key, value);
            }
        });
        int totalStock = Math.max(0, mapper.toInt(prize.get("totalStock")));
        int remainStock = Math.max(0, mapper.toInt(prize.get("remainStock")));
        prize.put("remainStock", Math.min(totalStock, remainStock));
        prize.put("updatedTime", LocalDateTime.now());
        mapper.updateRecord("mkt_lottery_prize", id, prize);
        mapper.addOperLog(session.adminId(), "积分抽奖", "UPDATE_PRIZE", requestUri, body);
        return prizeRow(prize);
    }

    @Override
    public void deletePrize(AdminSession session, Long id, String requestUri) {
        Map<String, Object> prize = mapper.getById("mkt_lottery_prize", id, "抽奖奖品");
        Map<String, Object> activity = mapper.getById("mkt_lottery_activity", mapper.toLong(prize.get("activityId")), "抽奖活动");
        requireSchoolScope(session, mapper.toLong(activity.get("schoolId")), "无权删除该奖品");
        mapper.deleteRecord("mkt_lottery_prize", id);
        mapper.addOperLog(session.adminId(), "积分抽奖", "DELETE_PRIZE", requestUri, id);
    }

    @Override
    public List<Map<String, Object>> drawRecords(AdminSession session, Long activityId, Long userId) {
        Long scopeSchoolId = session.superAdmin() ? null : session.schoolId();
        return mapper.listLotteryDrawRecords().stream()
            .filter(item -> activityId == null || Objects.equals(mapper.toLong(item.get("activityId")), activityId))
            .filter(item -> userId == null || Objects.equals(mapper.toLong(item.get("userId")), userId))
            .filter(item -> scopeSchoolId == null || Objects.equals(mapper.toLong(item.get("schoolId")), scopeSchoolId))
            .sorted(Comparator.comparing(item -> sortTime(item.get("createdTime")), Comparator.reverseOrder()))
            .map(this::drawRecordRow)
            .toList();
    }

    @Override
    public List<Map<String, Object>> pointLedgers(AdminSession session, Long userId, String bizType) {
        Long scopeSchoolId = session.superAdmin() ? null : session.schoolId();
        return mapper.listPointLedgers().stream()
            .filter(item -> userId == null || Objects.equals(mapper.toLong(item.get("userId")), userId))
            .filter(item -> bizType == null || bizType.isBlank() || Objects.equals(String.valueOf(item.get("bizType")), bizType))
            .filter(item -> scopeSchoolId == null || Objects.equals(mapper.toLong(item.get("schoolId")), scopeSchoolId))
            .sorted(Comparator.comparing(item -> sortTime(item.get("createdTime")), Comparator.reverseOrder()))
            .map(this::pointLedgerRow)
            .toList();
    }

    @Override
    public Map<String, Object> manualAdjust(AdminSession session, LotteryManualAdjustRequestDTO body, String requestUri) {
        if (body == null || body.getUserId() == null) {
            throw new BizException("用户不能为空");
        }
        if (body.getPointsDelta() == null || body.getPointsDelta() == 0) {
            throw new BizException("积分调整值不能为0");
        }
        Map<String, Object> user = mapper.getById("usr_user", body.getUserId(), "用户");
        Long campusId = mapper.toLong(user.get("campusId"));
        Long schoolId = mapper.schoolIdByCampusId(campusId);
        if (schoolId == null || campusId == null) {
            throw new BizException("用户尚未绑定学校和校区");
        }
        requireSchoolScope(session, schoolId, "无权调整其他学校用户积分");
        Map<String, Object> ledger = pointLotteryService.adjustPoints(
            body.getUserId(),
            schoolId,
            campusId,
            body.getPointsDelta(),
            "ADMIN_ADJUST",
            mapper.nextCode("ADJ"),
            body.getRemark() == null || body.getRemark().isBlank() ? "后台手工调分" : body.getRemark()
        );
        mapper.addOperLog(session.adminId(), "积分抽奖", "MANUAL_ADJUST_POINTS", requestUri, body);
        return pointLedgerRow(ledger);
    }

    @Override
    public Map<String, Object> rules() {
        return Map.of(
            "orderFinishPoints", pointLotteryService.intRule("point.order.finish", 10),
            "orderPayPoints", pointLotteryService.intRule("point.order.pay", 0),
            "dailySignPoints", pointLotteryService.intRule("point.signin.daily", pointLotteryService.intRule("point.login.daily", 0))
        );
    }

    @Override
    public Map<String, Object> updateRules(AdminSession session, Map<String, Object> body, String requestUri) {
        int orderFinishPoints = Math.max(0, mapper.toInt(body.getOrDefault("orderFinishPoints", 10)));
        int orderPayPoints = Math.max(0, mapper.toInt(body.getOrDefault("orderPayPoints", 0)));
        Object signValue = body.containsKey("dailySignPoints")
            ? body.get("dailySignPoints")
            : body.getOrDefault("dailyLoginPoints", 0);
        int dailySignPoints = Math.max(0, mapper.toInt(signValue));
        pointLotteryService.upsertIntRule("point.order.finish", orderFinishPoints, "订单完成奖励积分", "用户确认完成订单时发放");
        pointLotteryService.upsertIntRule("point.order.pay", orderPayPoints, "订单支付奖励积分", "用户支付订单时发放");
        pointLotteryService.upsertIntRule("point.signin.daily", dailySignPoints, "每日签到奖励积分", "用户每日签到时发放");
        pointLotteryService.upsertIntRule("point.login.daily", dailySignPoints, "每日签到奖励积分（兼容）", "兼容旧版本参数");
        mapper.addOperLog(session.adminId(), "积分抽奖", "UPDATE_POINT_RULES", requestUri, body);
        return rules();
    }

    private Long resolveSchoolIdForWrite(AdminSession session, Object schoolValue) {
        if (session.superAdmin()) {
            Long schoolId = mapper.toLong(schoolValue);
            if (schoolId == null) {
                throw new BizException("学校不能为空");
            }
            return schoolId;
        }
        Long schoolId = session.schoolId();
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
        LocalDateTime parsed = mapper.toLocalDateTime(value);
        return parsed == null ? defaultValue : parsed;
    }

    private boolean active(Map<String, Object> item) {
        Integer status = mapper.toInt(item.get("status"));
        Integer deleted = mapper.toInt(item.get("deleted"));
        return (status == null || status == 1) && (deleted == null || deleted == 0);
    }

    private LocalDateTime sortTime(Object value) {
        LocalDateTime time = mapper.toLocalDateTime(value);
        return time == null ? LocalDateTime.MIN : time;
    }

    private Map<String, Object> activityRow(Map<String, Object> source) {
        Map<String, Object> row = new LinkedHashMap<>(source);
        Long schoolId = mapper.toLong(source.get("schoolId"));
        Long campusId = mapper.toLong(source.get("campusId"));
        Map<String, Object> school = mapper.schoolById(schoolId);
        Map<String, Object> campus = campusId == null ? null : mapper.listCampuses().stream()
            .filter(item -> Objects.equals(mapper.toLong(item.get("id")), campusId))
            .findFirst()
            .orElse(null);
        row.put("schoolName", school == null ? null : school.get("schoolName"));
        row.put("campusName", campus == null ? "全校区" : campus.get("campusName"));
        long prizeCount = mapper.listLotteryPrizes().stream()
            .filter(this::active)
            .filter(item -> Objects.equals(mapper.toLong(item.get("activityId")), mapper.toLong(source.get("id"))))
            .count();
        int remainStock = mapper.listLotteryPrizes().stream()
            .filter(this::active)
            .filter(item -> Objects.equals(mapper.toLong(item.get("activityId")), mapper.toLong(source.get("id"))))
            .mapToInt(item -> Math.max(mapper.toInt(item.get("remainStock")), 0))
            .sum();
        row.put("prizeCount", prizeCount);
        row.put("remainStock", remainStock);
        return row;
    }

    private Map<String, Object> prizeRow(Map<String, Object> source) {
        Map<String, Object> row = new LinkedHashMap<>(source);
        Long templateId = mapper.toLong(source.get("couponTemplateId"));
        if (templateId != null) {
            Map<String, Object> template = mapper.listCouponTemplates().stream()
                .filter(item -> Objects.equals(mapper.toLong(item.get("id")), templateId))
                .findFirst()
                .orElse(null);
            row.put("couponTemplateName", template == null ? null : template.get("couponName"));
        }
        return row;
    }

    private Map<String, Object> drawRecordRow(Map<String, Object> source) {
        Map<String, Object> row = new LinkedHashMap<>(source);
        Map<String, Object> user = mapper.listUsers().stream()
            .filter(item -> Objects.equals(mapper.toLong(item.get("id")), mapper.toLong(source.get("userId"))))
            .findFirst()
            .orElse(null);
        Map<String, Object> activity = mapper.listLotteryActivities().stream()
            .filter(item -> Objects.equals(mapper.toLong(item.get("id")), mapper.toLong(source.get("activityId"))))
            .findFirst()
            .orElse(null);
        row.put("userNickname", user == null ? null : user.get("nickname"));
        row.put("userPhone", user == null ? null : user.get("phone"));
        row.put("activityName", activity == null ? null : activity.get("activityName"));
        return row;
    }

    private Map<String, Object> pointLedgerRow(Map<String, Object> source) {
        Map<String, Object> row = new LinkedHashMap<>(source);
        Map<String, Object> user = mapper.listUsers().stream()
            .filter(item -> Objects.equals(mapper.toLong(item.get("id")), mapper.toLong(source.get("userId"))))
            .findFirst()
            .orElse(null);
        row.put("userNickname", user == null ? null : user.get("nickname"));
        row.put("userPhone", user == null ? null : user.get("phone"));
        return row;
    }

    private void requireSchoolScope(AdminSession session, Long schoolId, String message) {
        if (session.superAdmin()) {
            return;
        }
        if (!Objects.equals(session.schoolId(), schoolId)) {
            throw new BizException(403, message);
        }
    }
}
