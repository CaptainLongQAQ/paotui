package com.yule.admin.service;

import com.yule.admin.common.BizException;
import com.yule.admin.mapper.common.LegacyStoreMapper;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.locks.ReentrantLock;
import org.springframework.stereotype.Service;

@Service
public class PointLotteryService {

    private final LegacyStoreMapper store;
    private final Map<Long, ReentrantLock> accountLocks = new ConcurrentHashMap<>();
    private final Map<Long, ReentrantLock> activityLocks = new ConcurrentHashMap<>();
    private final Map<String, ReentrantLock> signInLocks = new ConcurrentHashMap<>();

    public PointLotteryService(LegacyStoreMapper store) {
        this.store = store;
    }

    public Map<String, Object> overview(Long userId, Long schoolId, Long campusId) {
        Map<String, Object> account = ensureAccount(userId, schoolId, campusId);
        LocalDate today = LocalDate.now();
        int todayEarned = store.listPointLedgers().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("userId")), userId))
            .filter(item -> Objects.equals(store.toLong(item.get("schoolId")), schoolId))
            .filter(item -> Objects.equals(store.toLong(item.get("campusId")), campusId))
            .filter(item -> {
                LocalDateTime time = store.toLocalDateTime(item.get("createdTime"));
                return time != null && Objects.equals(time.toLocalDate(), today);
            })
            .mapToInt(item -> Math.max(store.toInt(item.get("pointsDelta")), 0))
            .sum();
        int todaySpent = store.listPointLedgers().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("userId")), userId))
            .filter(item -> Objects.equals(store.toLong(item.get("schoolId")), schoolId))
            .filter(item -> Objects.equals(store.toLong(item.get("campusId")), campusId))
            .filter(item -> {
                LocalDateTime time = store.toLocalDateTime(item.get("createdTime"));
                return time != null && Objects.equals(time.toLocalDate(), today);
            })
            .mapToInt(item -> Math.abs(Math.min(store.toInt(item.get("pointsDelta")), 0)))
            .sum();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("accountId", account.get("id"));
        result.put("availablePoints", store.toInt(account.get("availablePoints")));
        result.put("totalEarnedPoints", store.toInt(account.get("totalEarnedPoints")));
        result.put("totalSpentPoints", store.toInt(account.get("totalSpentPoints")));
        result.put("todayEarnedPoints", todayEarned);
        result.put("todaySpentPoints", todaySpent);
        return result;
    }

    public List<Map<String, Object>> listPointRecords(Long userId, Long schoolId, Long campusId) {
        return store.listPointLedgers().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("userId")), userId))
            .filter(item -> schoolId == null || Objects.equals(store.toLong(item.get("schoolId")), schoolId))
            .filter(item -> campusId == null || Objects.equals(store.toLong(item.get("campusId")), campusId))
            .sorted(Comparator.comparing(item -> sortTime(item.get("createdTime")), Comparator.reverseOrder()))
            .map(this::pointLedgerView)
            .toList();
    }

    public Map<String, Object> signInStatus(Long userId, Long schoolId, Long campusId) {
        LocalDate today = LocalDate.now();
        List<Map<String, Object>> records = store.listPointSignInRecords().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("userId")), userId))
            .filter(item -> Objects.equals(store.toLong(item.get("schoolId")), schoolId))
            .filter(item -> Objects.equals(store.toLong(item.get("campusId")), campusId))
            .sorted(Comparator.comparing(item -> String.valueOf(item.get("signDate")), Comparator.reverseOrder()))
            .toList();
        Set<LocalDate> signedDays = new HashSet<>();
        records.forEach(item -> signedDays.add(LocalDate.parse(String.valueOf(item.get("signDate")))));
        boolean signedToday = signedDays.contains(today);
        int continuousDays = calculateContinuousDays(signedDays, today);
        int rewardPoints = intRule("point.signin.daily", intRule("point.login.daily", 2));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("signedToday", signedToday);
        result.put("canSignIn", !signedToday);
        result.put("continuousDays", continuousDays);
        result.put("totalSignedDays", signedDays.size());
        result.put("todayRewardPoints", rewardPoints);
        result.put("lastSignDate", records.isEmpty() ? null : records.get(0).get("signDate"));
        return result;
    }

    public Map<String, Object> signIn(Long userId, Long schoolId, Long campusId) {
        String lockKey = userId + "_" + schoolId + "_" + campusId;
        ReentrantLock lock = signInLocks.computeIfAbsent(lockKey, key -> new ReentrantLock());
        lock.lock();
        try {
            Map<String, Object> status = signInStatus(userId, schoolId, campusId);
            if (Boolean.TRUE.equals(status.get("signedToday"))) {
                throw new BizException("今日已签到，请明日再来");
            }
            LocalDate today = LocalDate.now();
            int rewardPoints = Math.max(0, intRule("point.signin.daily", intRule("point.login.daily", 2)));
            int beforeContinuous = Math.max(0, toInt(status.get("continuousDays")));
            int continuousDays = beforeContinuous + 1;
            store.insertRecord("mkt_point_sign_in_record", store.record(
                "signNo", store.nextCode("SGN"),
                "userId", userId,
                "schoolId", schoolId,
                "campusId", campusId,
                "signDate", today,
                "rewardPoints", rewardPoints,
                "continuousDays", continuousDays,
                "createdTime", LocalDateTime.now()
            ));
            if (rewardPoints > 0) {
                awardPoints(userId, schoolId, campusId, rewardPoints, "DAILY_SIGNIN", today.toString(), "每日签到奖励积分");
            }
            Map<String, Object> latestStatus = signInStatus(userId, schoolId, campusId);
            latestStatus.put("rewardPoints", rewardPoints);
            return latestStatus;
        } finally {
            lock.unlock();
        }
    }

    public List<Map<String, Object>> listSignInRecords(Long userId, Long schoolId, Long campusId, int limit) {
        int safeLimit = Math.max(1, limit);
        return store.listPointSignInRecords().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("userId")), userId))
            .filter(item -> Objects.equals(store.toLong(item.get("schoolId")), schoolId))
            .filter(item -> Objects.equals(store.toLong(item.get("campusId")), campusId))
            .sorted(Comparator.comparing(item -> String.valueOf(item.get("signDate")), Comparator.reverseOrder()))
            .limit(safeLimit)
            .map(item -> {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", item.get("id"));
                row.put("signNo", item.get("signNo"));
                row.put("signDate", item.get("signDate"));
                row.put("rewardPoints", item.get("rewardPoints"));
                row.put("continuousDays", item.get("continuousDays"));
                row.put("createdTime", item.get("createdTime"));
                return row;
            })
            .toList();
    }

    public List<Map<String, Object>> listAvailableActivities(Long schoolId, Long campusId) {
        LocalDateTime now = LocalDateTime.now();
        return store.listLotteryActivities().stream()
            .filter(this::active)
            .filter(item -> Objects.equals(store.toLong(item.get("schoolId")), schoolId))
            .filter(item -> {
                Long targetCampusId = store.toLong(item.get("campusId"));
                return targetCampusId == null || Objects.equals(targetCampusId, campusId);
            })
            .filter(item -> {
                LocalDateTime start = store.toLocalDateTime(item.get("startTime"));
                LocalDateTime end = store.toLocalDateTime(item.get("endTime"));
                boolean started = start == null || !now.isBefore(start);
                boolean notEnd = end == null || !now.isAfter(end);
                return started && notEnd;
            })
            .sorted(Comparator.comparing(item -> sortTime(item.get("startTime")), Comparator.reverseOrder()))
            .map(this::activityViewForApp)
            .toList();
    }

    public Map<String, Object> activityDetail(Long activityId, Long schoolId, Long campusId) {
        Map<String, Object> activity = store.getById("mkt_lottery_activity", activityId, "抽奖活动");
        checkActivityScope(activity, schoolId, campusId);
        Map<String, Object> result = activityViewForApp(activity);
        List<Map<String, Object>> prizes = store.listLotteryPrizes().stream()
            .filter(this::active)
            .filter(item -> Objects.equals(store.toLong(item.get("activityId")), activityId))
            .sorted((left, right) -> Integer.compare(store.toInt(left.get("sortNo")), store.toInt(right.get("sortNo"))))
            .map(this::prizeView)
            .toList();
        result.put("prizes", prizes);
        return result;
    }

    public Map<String, Object> draw(Long userId, Long schoolId, Long campusId, Long activityId, String requestId) {
        if (requestId == null || requestId.isBlank()) {
            throw new BizException("请求标识不能为空");
        }
        Map<String, Object> existing = store.listLotteryDrawRecords().stream()
            .filter(item -> Objects.equals(String.valueOf(item.get("requestId")), requestId))
            .filter(item -> Objects.equals(store.toLong(item.get("userId")), userId))
            .findFirst()
            .orElse(null);
        if (existing != null) {
            return drawView(existing, userId, schoolId, campusId);
        }

        Map<String, Object> activity = store.getById("mkt_lottery_activity", activityId, "抽奖活动");
        checkActivityScope(activity, schoolId, campusId);
        validateActivityRunning(activity);

        ReentrantLock lock = activityLocks.computeIfAbsent(activityId, key -> new ReentrantLock());
        lock.lock();
        try {
            Map<String, Object> idempotentRecord = store.listLotteryDrawRecords().stream()
                .filter(item -> Objects.equals(String.valueOf(item.get("requestId")), requestId))
                .filter(item -> Objects.equals(store.toLong(item.get("userId")), userId))
                .findFirst()
                .orElse(null);
            if (idempotentRecord != null) {
                return drawView(idempotentRecord, userId, schoolId, campusId);
            }

            validateDrawLimit(userId, activity);
            int costPoints = Math.max(0, store.toInt(activity.get("costPoints")));
            if (costPoints > 0) {
                consumePoints(userId, schoolId, campusId, costPoints, "LOTTERY_DRAW", requestId, "参与积分抽奖");
            }

            Map<String, Object> selectedPrize = weightedPrizePick(activityId);
            boolean isWin = selectedPrize != null && !"NONE".equalsIgnoreCase(String.valueOf(selectedPrize.get("prizeType")));
            if (isWin) {
                consumePrizeStock(selectedPrize);
            }

            Map<String, Object> drawRecord = store.insertRecord("mkt_lottery_draw_record", store.record(
                "drawNo", store.nextCode("DRAW"),
                "requestId", requestId,
                "activityId", activityId,
                "userId", userId,
                "schoolId", schoolId,
                "campusId", campusId,
                "costPoints", costPoints,
                "isWin", isWin ? 1 : 0,
                "prizeId", selectedPrize == null ? null : selectedPrize.get("id"),
                "prizeName", selectedPrize == null ? "谢谢参与" : selectedPrize.get("prizeName"),
                "prizeType", selectedPrize == null ? "NONE" : selectedPrize.get("prizeType"),
                "prizeValue", selectedPrize == null ? 0 : selectedPrize.get("prizeValue"),
                "createdTime", LocalDateTime.now()
            ));

            if (isWin) {
                deliverPrize(drawRecord, selectedPrize, userId, schoolId, campusId);
            }
            return drawView(drawRecord, userId, schoolId, campusId);
        } finally {
            lock.unlock();
        }
    }

    public List<Map<String, Object>> listMyDrawRecords(Long userId, Long schoolId, Long campusId) {
        return store.listLotteryDrawRecords().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("userId")), userId))
            .filter(item -> schoolId == null || Objects.equals(store.toLong(item.get("schoolId")), schoolId))
            .filter(item -> campusId == null || Objects.equals(store.toLong(item.get("campusId")), campusId))
            .sorted(Comparator.comparing(item -> sortTime(item.get("createdTime")), Comparator.reverseOrder()))
            .map(this::drawRecordView)
            .toList();
    }

    public List<Map<String, Object>> listMyWinRecords(Long userId, Long schoolId, Long campusId) {
        return store.listLotteryWinRecords().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("userId")), userId))
            .filter(item -> schoolId == null || Objects.equals(store.toLong(item.get("schoolId")), schoolId))
            .filter(item -> campusId == null || Objects.equals(store.toLong(item.get("campusId")), campusId))
            .sorted(Comparator.comparing(item -> sortTime(item.get("createdTime")), Comparator.reverseOrder()))
            .map(this::winRecordView)
            .toList();
    }

    public Map<String, Object> awardPoints(Long userId, Long schoolId, Long campusId, int points, String bizType, String bizId, String remark) {
        if (points <= 0) {
            return null;
        }
        if (bizId != null && !bizId.isBlank()) {
            Map<String, Object> existing = store.listPointLedgers().stream()
                .filter(item -> Objects.equals(store.toLong(item.get("userId")), userId))
                .filter(item -> Objects.equals(String.valueOf(item.get("changeType")), "EARN"))
                .filter(item -> Objects.equals(String.valueOf(item.get("bizType")), bizType))
                .filter(item -> Objects.equals(String.valueOf(item.get("bizId")), bizId))
                .findFirst()
                .orElse(null);
            if (existing != null) {
                return existing;
            }
        }
        return appendPoints(userId, schoolId, campusId, points, "EARN", bizType, bizId, remark);
    }

    public Map<String, Object> adjustPoints(Long userId, Long schoolId, Long campusId, int pointsDelta, String bizType, String bizId, String remark) {
        if (pointsDelta == 0) {
            throw new BizException("积分调整值不能为0");
        }
        String changeType = pointsDelta > 0 ? "ADJUST" : "SPEND";
        return appendPoints(userId, schoolId, campusId, pointsDelta, changeType, bizType, bizId, remark);
    }

    public int intRule(String paramKey, int defaultValue) {
        Map<String, Object> param = store.listSystemParams().stream()
            .filter(item -> Objects.equals(String.valueOf(item.get("paramKey")), paramKey))
            .findFirst()
            .orElse(null);
        if (param == null || param.get("paramValue") == null) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(String.valueOf(param.get("paramValue")));
        } catch (NumberFormatException exception) {
            return defaultValue;
        }
    }

    public Map<String, Object> upsertIntRule(String paramKey, int value, String paramName, String remark) {
        Map<String, Object> param = store.listSystemParams().stream()
            .filter(item -> Objects.equals(String.valueOf(item.get("paramKey")), paramKey))
            .findFirst()
            .orElse(null);
        if (param == null) {
            return store.insertRecord("sys_param", store.record(
                "paramKey", paramKey,
                "paramValue", String.valueOf(value),
                "paramName", paramName,
                "remark", remark,
                "createdTime", LocalDateTime.now(),
                "updatedTime", LocalDateTime.now()
            ));
        }
        param.put("paramValue", String.valueOf(value));
        param.put("paramName", paramName);
        param.put("remark", remark);
        param.put("updatedTime", LocalDateTime.now());
        store.updateRecord("sys_param", store.toLong(param.get("id")), param);
        return param;
    }

    public Map<String, Object> ensureAccount(Long userId, Long schoolId, Long campusId) {
        Map<String, Object> account = store.listPointAccounts().stream()
            .filter(this::active)
            .filter(item -> Objects.equals(store.toLong(item.get("userId")), userId))
            .filter(item -> Objects.equals(store.toLong(item.get("schoolId")), schoolId))
            .filter(item -> Objects.equals(store.toLong(item.get("campusId")), campusId))
            .findFirst()
            .orElse(null);
        if (account != null) {
            return account;
        }
        return store.insertRecord("mkt_point_account", store.record(
            "userId", userId,
            "schoolId", schoolId,
            "campusId", campusId,
            "availablePoints", 0,
            "totalEarnedPoints", 0,
            "totalSpentPoints", 0,
            "version", 0,
            "status", 1,
            "createdTime", LocalDateTime.now(),
            "updatedTime", LocalDateTime.now(),
            "deleted", 0
        ));
    }

    private Map<String, Object> appendPoints(Long userId, Long schoolId, Long campusId, int pointsDelta,
                                             String changeType, String bizType, String bizId, String remark) {
        Map<String, Object> account = ensureAccount(userId, schoolId, campusId);
        ReentrantLock lock = accountLocks.computeIfAbsent(store.toLong(account.get("id")), key -> new ReentrantLock());
        lock.lock();
        try {
            if (bizId != null && !bizId.isBlank()) {
                Map<String, Object> existing = store.listPointLedgers().stream()
                    .filter(item -> Objects.equals(store.toLong(item.get("userId")), userId))
                    .filter(item -> Objects.equals(String.valueOf(item.get("changeType")), changeType))
                    .filter(item -> Objects.equals(String.valueOf(item.get("bizType")), bizType))
                    .filter(item -> Objects.equals(String.valueOf(item.get("bizId")), bizId))
                    .findFirst()
                    .orElse(null);
                if (existing != null) {
                    return existing;
                }
            }

            int before = store.toInt(account.get("availablePoints"));
            int after = before + pointsDelta;
            if (after < 0) {
                throw new BizException("积分不足");
            }
            account.put("availablePoints", after);
            if (pointsDelta > 0) {
                account.put("totalEarnedPoints", store.toInt(account.get("totalEarnedPoints")) + pointsDelta);
            } else {
                account.put("totalSpentPoints", store.toInt(account.get("totalSpentPoints")) + Math.abs(pointsDelta));
            }
            account.put("version", store.toInt(account.get("version")) + 1);
            account.put("updatedTime", LocalDateTime.now());
            store.updateRecord("mkt_point_account", store.toLong(account.get("id")), account);

            return store.insertRecord("mkt_point_ledger", store.record(
                "accountId", account.get("id"),
                "userId", userId,
                "schoolId", schoolId,
                "campusId", campusId,
                "changeType", changeType,
                "bizType", bizType,
                "bizId", bizId,
                "pointsDelta", pointsDelta,
                "balanceBefore", before,
                "balanceAfter", after,
                "remark", remark,
                "createdTime", LocalDateTime.now()
            ));
        } finally {
            lock.unlock();
        }
    }

    private void consumePoints(Long userId, Long schoolId, Long campusId, int costPoints, String bizType, String bizId, String remark) {
        appendPoints(userId, schoolId, campusId, -Math.abs(costPoints), "SPEND", bizType, bizId, remark);
    }

    private Map<String, Object> weightedPrizePick(Long activityId) {
        List<Map<String, Object>> pool = store.listLotteryPrizes().stream()
            .filter(this::active)
            .filter(item -> Objects.equals(store.toLong(item.get("activityId")), activityId))
            .filter(item -> store.toInt(item.get("weight")) > 0)
            .filter(this::prizeAvailable)
            .toList();
        if (pool.isEmpty()) {
            return null;
        }
        int totalWeight = pool.stream().mapToInt(item -> store.toInt(item.get("weight"))).sum();
        if (totalWeight <= 0) {
            return null;
        }
        int random = ThreadLocalRandom.current().nextInt(totalWeight);
        int current = 0;
        for (Map<String, Object> prize : pool) {
            current += store.toInt(prize.get("weight"));
            if (random < current) {
                return prize;
            }
        }
        return pool.get(pool.size() - 1);
    }

    private boolean prizeAvailable(Map<String, Object> prize) {
        String prizeType = String.valueOf(prize.get("prizeType"));
        if ("NONE".equalsIgnoreCase(prizeType)) {
            return true;
        }
        return store.toInt(prize.get("remainStock")) > 0;
    }

    private void consumePrizeStock(Map<String, Object> prize) {
        if ("NONE".equalsIgnoreCase(String.valueOf(prize.get("prizeType")))) {
            return;
        }
        int remain = store.toInt(prize.get("remainStock"));
        if (remain <= 0) {
            throw new BizException("奖品库存不足");
        }
        prize.put("remainStock", remain - 1);
        prize.put("updatedTime", LocalDateTime.now());
        store.updateRecord("mkt_lottery_prize", store.toLong(prize.get("id")), prize);
    }

    private void deliverPrize(Map<String, Object> drawRecord, Map<String, Object> prize, Long userId, Long schoolId, Long campusId) {
        String prizeType = String.valueOf(prize.get("prizeType"));
        int prizeValue = Math.max(0, store.toInt(prize.get("prizeValue")));
        Map<String, Object> winRecord = new LinkedHashMap<>(store.record(
            "drawRecordId", drawRecord.get("id"),
            "activityId", drawRecord.get("activityId"),
            "prizeId", prize.get("id"),
            "userId", userId,
            "schoolId", schoolId,
            "campusId", campusId,
            "prizeName", prize.get("prizeName"),
            "prizeType", prizeType,
            "prizeValue", prizeValue,
            "deliverStatus", 0,
            "deliverType", prizeType,
            "deliverPayload", null,
            "deliveredTime", null,
            "expireTime", null,
            "createdTime", LocalDateTime.now(),
            "updatedTime", LocalDateTime.now()
        ));
        if ("COUPON".equalsIgnoreCase(prizeType)) {
            Long templateId = store.toLong(prize.get("couponTemplateId"));
            if (templateId == null) {
                throw new BizException("奖品配置异常：优惠券模板为空");
            }
            Map<String, Object> template = store.getById("mkt_coupon_template", templateId, "优惠券模板");
            LocalDateTime expireTime = store.toLocalDateTime(template.get("validEndTime"));
            if (expireTime == null) {
                expireTime = LocalDateTime.now().plusDays(30);
            }
            Map<String, Object> coupon = store.insertRecord("mkt_user_coupon", store.record(
                "couponTemplateId", templateId,
                "userId", userId,
                "couponCode", store.nextCode("CPN"),
                "status", 0,
                "receiveTime", LocalDateTime.now(),
                "useTime", null,
                "expireTime", expireTime,
                "orderId", null,
                "createdTime", LocalDateTime.now(),
                "updatedTime", LocalDateTime.now()
            ));
            winRecord.put("deliverStatus", 1);
            winRecord.put("deliverPayload", "已发放优惠券：" + coupon.get("couponCode"));
            winRecord.put("deliveredTime", LocalDateTime.now());
            winRecord.put("expireTime", expireTime);
        } else if ("POINTS".equalsIgnoreCase(prizeType)) {
            awardPoints(userId, schoolId, campusId, prizeValue, "LOTTERY_PRIZE", String.valueOf(drawRecord.get("id")), "抽奖奖励积分");
            winRecord.put("deliverStatus", 1);
            winRecord.put("deliverPayload", "已发放积分：" + prizeValue);
            winRecord.put("deliveredTime", LocalDateTime.now());
        } else {
            winRecord.put("deliverStatus", 1);
            winRecord.put("deliverPayload", "感谢参与");
            winRecord.put("deliveredTime", LocalDateTime.now());
        }
        store.insertRecord("mkt_lottery_win_record", winRecord);
    }

    private void validateDrawLimit(Long userId, Map<String, Object> activity) {
        Long activityId = store.toLong(activity.get("id"));
        int dailyLimit = Math.max(0, store.toInt(activity.get("dailyLimitPerUser")));
        int totalLimit = Math.max(0, store.toInt(activity.get("totalLimitPerUser")));
        List<Map<String, Object>> history = store.listLotteryDrawRecords().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("activityId")), activityId))
            .filter(item -> Objects.equals(store.toLong(item.get("userId")), userId))
            .toList();
        if (totalLimit > 0 && history.size() >= totalLimit) {
            throw new BizException("您已达到该活动抽奖次数上限");
        }
        if (dailyLimit > 0) {
            long dailyCount = history.stream()
                .filter(item -> {
                    LocalDateTime time = store.toLocalDateTime(item.get("createdTime"));
                    return time != null && Objects.equals(time.toLocalDate(), LocalDate.now());
                })
                .count();
            if (dailyCount >= dailyLimit) {
                throw new BizException("今日抽奖次数已达上限");
            }
        }
    }

    private void validateActivityRunning(Map<String, Object> activity) {
        if (!active(activity)) {
            throw new BizException("活动已停用");
        }
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startTime = store.toLocalDateTime(activity.get("startTime"));
        LocalDateTime endTime = store.toLocalDateTime(activity.get("endTime"));
        if (startTime != null && now.isBefore(startTime)) {
            throw new BizException("活动未开始");
        }
        if (endTime != null && now.isAfter(endTime)) {
            throw new BizException("活动已结束");
        }
    }

    private void checkActivityScope(Map<String, Object> activity, Long schoolId, Long campusId) {
        Long activitySchoolId = store.toLong(activity.get("schoolId"));
        Long activityCampusId = store.toLong(activity.get("campusId"));
        if (!Objects.equals(activitySchoolId, schoolId)) {
            throw new BizException(403, "无权参与该活动");
        }
        if (activityCampusId != null && !Objects.equals(activityCampusId, campusId)) {
            throw new BizException(403, "该活动不在当前校区范围");
        }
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

    private Map<String, Object> drawView(Map<String, Object> drawRecord, Long userId, Long schoolId, Long campusId) {
        Map<String, Object> data = drawRecordView(drawRecord);
        Map<String, Object> account = ensureAccount(userId, schoolId, campusId);
        data.put("availablePoints", store.toInt(account.get("availablePoints")));
        return data;
    }

    private Map<String, Object> drawRecordView(Map<String, Object> drawRecord) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", drawRecord.get("id"));
        row.put("drawNo", drawRecord.get("drawNo"));
        row.put("requestId", drawRecord.get("requestId"));
        row.put("activityId", drawRecord.get("activityId"));
        row.put("userId", drawRecord.get("userId"));
        row.put("costPoints", drawRecord.get("costPoints"));
        row.put("isWin", store.toInt(drawRecord.get("isWin")) == 1);
        row.put("prizeId", drawRecord.get("prizeId"));
        row.put("prizeName", drawRecord.get("prizeName"));
        row.put("prizeType", drawRecord.get("prizeType"));
        row.put("prizeValue", drawRecord.get("prizeValue"));
        row.put("createdTime", drawRecord.get("createdTime"));
        return row;
    }

    private Map<String, Object> winRecordView(Map<String, Object> winRecord) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", winRecord.get("id"));
        row.put("drawRecordId", winRecord.get("drawRecordId"));
        row.put("activityId", winRecord.get("activityId"));
        row.put("prizeId", winRecord.get("prizeId"));
        row.put("prizeName", winRecord.get("prizeName"));
        row.put("prizeType", winRecord.get("prizeType"));
        row.put("prizeValue", winRecord.get("prizeValue"));
        row.put("deliverStatus", winRecord.get("deliverStatus"));
        row.put("deliverType", winRecord.get("deliverType"));
        row.put("deliverPayload", winRecord.get("deliverPayload"));
        row.put("deliveredTime", winRecord.get("deliveredTime"));
        row.put("expireTime", winRecord.get("expireTime"));
        row.put("createdTime", winRecord.get("createdTime"));
        return row;
    }

    private Map<String, Object> pointLedgerView(Map<String, Object> ledger) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", ledger.get("id"));
        row.put("accountId", ledger.get("accountId"));
        row.put("userId", ledger.get("userId"));
        row.put("changeType", ledger.get("changeType"));
        row.put("bizType", ledger.get("bizType"));
        row.put("bizId", ledger.get("bizId"));
        row.put("pointsDelta", ledger.get("pointsDelta"));
        row.put("balanceBefore", ledger.get("balanceBefore"));
        row.put("balanceAfter", ledger.get("balanceAfter"));
        row.put("remark", ledger.get("remark"));
        row.put("createdTime", ledger.get("createdTime"));
        return row;
    }

    private Map<String, Object> activityViewForApp(Map<String, Object> activity) {
        Long activityId = store.toLong(activity.get("id"));
        int prizeCount = (int) store.listLotteryPrizes().stream()
            .filter(this::active)
            .filter(item -> Objects.equals(store.toLong(item.get("activityId")), activityId))
            .count();
        int totalStock = store.listLotteryPrizes().stream()
            .filter(this::active)
            .filter(item -> Objects.equals(store.toLong(item.get("activityId")), activityId))
            .mapToInt(item -> Math.max(store.toInt(item.get("remainStock")), 0))
            .sum();

        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", activity.get("id"));
        row.put("activityCode", activity.get("activityCode"));
        row.put("activityName", activity.get("activityName"));
        row.put("schoolId", activity.get("schoolId"));
        row.put("campusId", activity.get("campusId"));
        row.put("costPoints", activity.get("costPoints"));
        row.put("dailyLimitPerUser", activity.get("dailyLimitPerUser"));
        row.put("totalLimitPerUser", activity.get("totalLimitPerUser"));
        row.put("startTime", activity.get("startTime"));
        row.put("endTime", activity.get("endTime"));
        row.put("prizeCount", prizeCount);
        row.put("remainStock", totalStock);
        row.put("status", activity.get("status"));
        return row;
    }

    private Map<String, Object> prizeView(Map<String, Object> prize) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", prize.get("id"));
        row.put("activityId", prize.get("activityId"));
        row.put("prizeName", prize.get("prizeName"));
        row.put("prizeType", prize.get("prizeType"));
        row.put("prizeValue", prize.get("prizeValue"));
        row.put("couponTemplateId", prize.get("couponTemplateId"));
        row.put("weight", prize.get("weight"));
        row.put("totalStock", prize.get("totalStock"));
        row.put("remainStock", prize.get("remainStock"));
        row.put("sortNo", prize.get("sortNo"));
        row.put("status", prize.get("status"));
        return row;
    }

    public List<Map<String, Object>> allDrawRecords() {
        return new ArrayList<>(store.listLotteryDrawRecords());
    }

    public List<Map<String, Object>> allActivities() {
        return new ArrayList<>(store.listLotteryActivities());
    }

    public List<Map<String, Object>> allPrizes() {
        return new ArrayList<>(store.listLotteryPrizes());
    }

    private int calculateContinuousDays(Set<LocalDate> signedDays, LocalDate today) {
        if (signedDays.isEmpty()) {
            return 0;
        }
        LocalDate cursor = signedDays.contains(today) ? today : today.minusDays(1);
        int count = 0;
        while (signedDays.contains(cursor)) {
            count++;
            cursor = cursor.minusDays(1);
        }
        return count;
    }

    private int toInt(Object value) {
        if (value == null) {
            return 0;
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(value));
        } catch (NumberFormatException exception) {
            return 0;
        }
    }
}
