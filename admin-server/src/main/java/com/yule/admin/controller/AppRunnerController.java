package com.yule.admin.controller;

import com.yule.admin.common.ApiResponse;
import com.yule.admin.common.BizException;
import com.yule.admin.store.InMemoryDataStore;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/app/runner")
@Validated
public class AppRunnerController extends BaseAppController {

    private final InMemoryDataStore store;

    public AppRunnerController(InMemoryDataStore store) {
        this.store = store;
    }

    @GetMapping("/status")
    public ApiResponse<Map<String, Object>> status(HttpServletRequest request) {
        Map<String, Object> profile = currentRunnerProfile(request, store);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", resolveRunnerStatus(currentUserId(request), profile));
        data.put("serviceStatus", runnerServiceStatus(profile));
        data.put("runnerId", profile == null ? null : profile.get("id"));
        data.put("runnerNo", profile == null ? null : profile.get("runnerNo"));
        data.put("processingCount", profile == null ? 0 : processingOrderCount(store.toLong(profile.get("id"))));
        data.put("hallCount", profile == null || store.toInt(profile.get("authStatus")) != 1 ? 0 : availableHallOrders(profile).size());
        return ApiResponse.success(data);
    }

    @PostMapping("/apply")
    public ApiResponse<Map<String, Object>> apply(HttpServletRequest request, @RequestBody ApplyRunnerRequest body) {
        Map<String, Object> user = currentUser(request, store);
        requireSchoolCampusSelected(request, store);
        Long userId = currentUserId(request);
        Long defaultCampusId = store.toLong(user.get("campusId"));
        Long campusId = body.campusId() != null ? body.campusId() : defaultCampusId;
        Long schoolId = store.schoolIdByCampusId(defaultCampusId);
        ensureCampusInSchool(store, schoolId, campusId);
        LocalDateTime now = LocalDateTime.now();

        Map<String, Object> apply = store.insertRecord("usr_runner_apply", store.record(
            "userId", userId,
            "realName", body.realName(),
            "phone", body.phone(),
            "studentNo", body.studentNo(),
            "campusId", campusId,
            "idCardNo", body.idCard(),
            "avatarImg", body.avatarImg(),
            "studentCardImg", body.studentCardImg(),
            "status", 1,
            "rejectReason", null,
            "auditAdminId", 1L,
            "auditTime", now,
            "createdTime", now,
            "updatedTime", now,
            "deleted", 0
        ));

        user.put("phone", body.phone());
        user.put("campusId", campusId);
        user.put("updatedTime", now);
        store.updateRecord("usr_user", userId, user);

        Map<String, Object> profile = currentRunnerProfile(request, store);
        if (profile == null) {
            profile = store.insertRecord("usr_runner_profile", store.record(
                "userId", userId,
                "runnerNo", store.nextCode("R"),
                "campusId", campusId,
                "serviceStatus", 1,
                "authStatus", 1,
                "creditScore", 100,
                "totalOrderCount", 0,
                "totalIncome", 0D,
                "goodRatingRate", 100D,
                "avgRating", 5D,
                "maxProcessingCount", 3,
                "lastActiveTime", now,
                "status", 1,
                "createdTime", now,
                "updatedTime", now,
                "deleted", 0
            ));
        } else {
            profile.put("campusId", campusId);
            profile.put("serviceStatus", 1);
            profile.put("authStatus", 1);
            profile.put("status", 1);
            profile.put("lastActiveTime", now);
            profile.put("updatedTime", now);
            store.updateRecord("usr_runner_profile", store.toLong(profile.get("id")), profile);
        }
        ensureRunnerAccount(store.toLong(profile.get("id")));
        return ApiResponse.success(applyDetailData(apply, profile));
    }

    @GetMapping("/apply/detail")
    public ApiResponse<Map<String, Object>> applyDetail(HttpServletRequest request) {
        Map<String, Object> profile = currentRunnerProfile(request, store);
        Map<String, Object> apply = latestApply(currentUserId(request));
        if (apply == null) {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("status", resolveRunnerStatus(currentUserId(request), profile));
            data.put("serviceStatus", runnerServiceStatus(profile));
            return ApiResponse.success(data);
        }
        return ApiResponse.success(applyDetailData(apply, profile));
    }

    @GetMapping("/order-hall")
    public ApiResponse<List<Map<String, Object>>> orderHall(HttpServletRequest request) {
        Map<String, Object> profile = currentRunnerProfile(request, store);
        if (profile == null || store.toInt(profile.get("authStatus")) != 1) {
            return ApiResponse.success(List.of());
        }
        return ApiResponse.success(availableHallOrders(profile).stream().map(this::miniRunnerOrder).toList());
    }

    @GetMapping("/order-hall/{orderId}")
    public ApiResponse<Map<String, Object>> hallOrderDetail(HttpServletRequest request, @PathVariable Long orderId) {
        Map<String, Object> profile = requireApprovedRunner(request);
        Map<String, Object> order = store.enrichOrder(store.getById("ord_order", orderId, "订单"));
        if (!canViewHallOrder(profile, order)) {
            throw new BizException(403, "当前订单不在抢单大厅中");
        }
        return ApiResponse.success(miniRunnerOrderDetail(order));
    }

    @PostMapping("/orders/{orderId}/accept")
    public ApiResponse<Map<String, Object>> acceptOrder(HttpServletRequest request, @PathVariable Long orderId) {
        Map<String, Object> profile = requireApprovedRunner(request);
        ensureRunnerCanTakeOrders(profile);

        Map<String, Object> order = store.getById("ord_order", orderId, "订单");
        if (!canViewHallOrder(profile, order)) {
            throw new BizException("该订单不可接单");
        }

        LocalDateTime now = LocalDateTime.now();
        order.put("runnerId", profile.get("id"));
        order.put("orderStatus", "ACCEPTED");
        order.put("acceptTime", now);
        order.put("updatedTime", now);
        store.updateRecord("ord_order", orderId, order);
        profile.put("lastActiveTime", now);
        profile.put("updatedTime", now);
        store.updateRecord("usr_runner_profile", store.toLong(profile.get("id")), profile);

        store.insertRecord("ord_order_assign", store.record(
            "orderId", orderId,
            "assignType", "抢单",
            "runnerId", profile.get("id"),
            "assignAdminId", null,
            "assignStatus", 1,
            "remark", "跑腿员自主接单",
            "createdTime", now
        ));

        appendOrderLog(orderId, "WAIT_ACCEPT", "ACCEPTED", profile, "跑腿员接单", null);
        return ApiResponse.success(miniRunnerOrderDetail(store.enrichOrder(store.getById("ord_order", orderId, "订单"))));
    }

    @GetMapping("/orders")
    public ApiResponse<List<Map<String, Object>>> myOrders(HttpServletRequest request) {
        Map<String, Object> profile = currentRunnerProfile(request, store);
        if (profile == null || store.toInt(profile.get("authStatus")) != 1) {
            return ApiResponse.success(List.of());
        }
        Long runnerId = store.toLong(profile.get("id"));
        return ApiResponse.success(store.listOrders().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("runnerId")), runnerId))
            .sorted(orderTimeComparator())
            .map(this::miniRunnerOrder)
            .toList());
    }

    @GetMapping("/orders/{orderId}")
    public ApiResponse<Map<String, Object>> myOrderDetail(HttpServletRequest request, @PathVariable Long orderId) {
        Map<String, Object> profile = requireApprovedRunner(request);
        Map<String, Object> order = store.enrichOrder(store.getById("ord_order", orderId, "订单"));
        Long runnerId = store.toLong(profile.get("id"));
        if (!Objects.equals(store.toLong(order.get("runnerId")), runnerId) && !canViewHallOrder(profile, order)) {
            throw new BizException(403, "无权查看该订单");
        }
        return ApiResponse.success(miniRunnerOrderDetail(order));
    }

    @PostMapping("/orders/{orderId}/{action}")
    public ApiResponse<Map<String, Object>> updateOrder(HttpServletRequest request,
                                                        @PathVariable Long orderId,
                                                        @PathVariable String action,
                                                        @RequestBody(required = false) RunnerOrderActionRequest body) {
        Map<String, Object> profile = requireApprovedRunner(request);
        Map<String, Object> order = store.getById("ord_order", orderId, "订单");
        if (!Objects.equals(store.toLong(order.get("runnerId")), store.toLong(profile.get("id")))) {
            throw new BizException(403, "当前订单未分配给你");
        }

        String currentStatus = String.valueOf(order.get("orderStatus"));
        String nextStatus = currentStatus;
        String remark;
        LocalDateTime now = LocalDateTime.now();
        String proofImg = body == null ? null : body.proofImg();

        switch (action) {
            case "pickup" -> {
                ensureStatus(currentStatus, List.of("ACCEPTED"), "订单当前不可执行取货");
                nextStatus = "IN_PROGRESS";
                order.put("pickupTime", now);
                remark = body == null || blank(body.remark()) ? "已取货，开始配送" : body.remark();
            }
            case "delivering" -> {
                ensureStatus(currentStatus, List.of("ACCEPTED", "IN_PROGRESS"), "订单当前不可更新为配送中");
                nextStatus = "IN_PROGRESS";
                remark = body == null || blank(body.remark()) ? "订单配送中" : body.remark();
            }
            case "delivered" -> {
                ensureStatus(currentStatus, List.of("ACCEPTED", "IN_PROGRESS"), "订单当前不可确认送达");
                nextStatus = "WAIT_CONFIRM";
                order.put("deliveryTime", now);
                remark = body == null || blank(body.remark()) ? "已送达，等待用户确认" : body.remark();
            }
            case "exception" -> {
                ensureStatus(currentStatus, List.of("ACCEPTED", "IN_PROGRESS", "WAIT_CONFIRM"), "订单当前不可上报异常");
                nextStatus = "AFTER_SALE";
                remark = body == null || blank(body.remark()) ? "配送异常，等待平台介入" : body.remark();
            }
            case "proof" -> {
                remark = body == null || blank(body.remark()) ? "补充履约凭证" : body.remark();
            }
            default -> throw new BizException("不支持的订单操作");
        }

        order.put("orderStatus", nextStatus);
        order.put("updatedTime", now);
        store.updateRecord("ord_order", orderId, order);

        profile.put("lastActiveTime", now);
        profile.put("updatedTime", now);
        store.updateRecord("usr_runner_profile", store.toLong(profile.get("id")), profile);

        appendOrderLog(orderId, currentStatus, nextStatus, profile, remark, proofImg);
        return ApiResponse.success(miniRunnerOrderDetail(store.enrichOrder(store.getById("ord_order", orderId, "订单"))));
    }

    @GetMapping("/income/overview")
    public ApiResponse<Map<String, Object>> incomeOverview(HttpServletRequest request) {
        Map<String, Object> profile = currentRunnerProfile(request, store);
        if (profile == null || store.toInt(profile.get("authStatus")) != 1) {
            return ApiResponse.success(zeroIncomeOverview());
        }
        Long runnerId = store.toLong(profile.get("id"));
        Map<String, Object> account = syncRunnerAccount(runnerId);
        double todayIncome = store.listRunnerIncomes().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("runnerId")), runnerId))
            .filter(item -> {
                LocalDateTime time = store.toLocalDateTime(item.get("createdTime"));
                return time != null && time.toLocalDate().equals(LocalDate.now());
            })
            .mapToDouble(item -> store.toDouble(item.get("amount")))
            .sum();
        long orderCount = store.listOrders().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("runnerId")), runnerId))
            .count();

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("totalIncome", store.toDouble(account.get("totalIncome")));
        data.put("withdrawable", store.toDouble(account.get("availableBalance")));
        data.put("frozenAmount", store.toDouble(account.get("frozenBalance")));
        data.put("withdrawnAmount", store.toDouble(account.get("totalWithdraw")));
        data.put("pendingWithdrawAmount", pendingWithdrawAmount(runnerId));
        data.put("minWithdrawAmount", withdrawMinAmount());
        data.put("orderCount", orderCount);
        data.put("todayIncome", round(todayIncome));
        data.put("serviceStatus", runnerServiceStatus(profile));
        return ApiResponse.success(data);
    }

    @GetMapping("/income/list")
    public ApiResponse<List<Map<String, Object>>> incomeList(HttpServletRequest request) {
        Map<String, Object> profile = currentRunnerProfile(request, store);
        if (profile == null || store.toInt(profile.get("authStatus")) != 1) {
            return ApiResponse.success(List.of());
        }
        Long runnerId = store.toLong(profile.get("id"));
        List<Map<String, Object>> records = new ArrayList<>();

        store.listRunnerIncomes().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("runnerId")), runnerId))
            .forEach(item -> {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", "income-" + item.get("id"));
                row.put("title", item.get("incomeType"));
                row.put("remark", item.get("remark"));
                row.put("amount", store.toDouble(item.get("amount")));
                row.put("createdTime", item.get("createdTime"));
                row.put("type", "INCOME");
                records.add(row);
            });

        store.listWithdraws().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("runnerId")), runnerId))
            .forEach(item -> {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", "withdraw-" + item.get("id"));
                row.put("title", "提现申请");
                row.put("remark", item.get("withdrawNo") + " - " + withdrawStatusText(store.toInt(item.get("status"))));
                row.put("amount", -store.toDouble(item.get("amount")));
                row.put("createdTime", item.get("createdTime"));
                row.put("type", "WITHDRAW");
                records.add(row);
            });

        records.sort((left, right) -> compareTime(right.get("createdTime"), left.get("createdTime")));
        return ApiResponse.success(records);
    }

    @PostMapping("/income/withdraw")
    public ApiResponse<Map<String, Object>> applyWithdraw(HttpServletRequest request, @RequestBody(required = false) RunnerWithdrawRequest body) {
        Map<String, Object> profile = requireApprovedRunner(request);
        Long runnerId = store.toLong(profile.get("id"));
        Map<String, Object> account = syncRunnerAccount(runnerId);
        double withdrawable = store.toDouble(account.get("availableBalance"));
        double minAmount = withdrawMinAmount();
        double amount = body == null || body.amount() == null ? withdrawable : round(body.amount());
        if (amount <= 0D) {
            throw new BizException("请输入正确的提现金额");
        }
        if (amount < minAmount) {
            throw new BizException("最低提现金额为" + minAmount + "元");
        }
        if (amount > withdrawable) {
            throw new BizException("提现金额不能超过可提现余额");
        }

        Map<String, Object> user = currentUser(request, store);
        LocalDateTime now = LocalDateTime.now();
        store.insertRecord("usr_runner_withdraw", store.record(
            "runnerId", runnerId,
            "withdrawNo", store.nextCode("WD"),
            "amount", round(amount),
            "serviceFee", 0D,
            "realAmount", round(amount),
            "accountType", "微信余额",
            "accountName", user.get("nickname"),
            "accountNo", user.get("phone"),
            "status", 0,
            "createdTime", now,
            "updatedTime", now
        ));

        Map<String, Object> latest = syncRunnerAccount(runnerId);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("amount", round(amount));
        data.put("withdrawable", store.toDouble(latest.get("availableBalance")));
        data.put("frozenAmount", store.toDouble(latest.get("frozenBalance")));
        data.put("withdrawnAmount", store.toDouble(latest.get("totalWithdraw")));
        data.put("pendingWithdrawAmount", pendingWithdrawAmount(runnerId));
        return ApiResponse.success(data);
    }

    @GetMapping("/profile")
    public ApiResponse<Map<String, Object>> profile(HttpServletRequest request) {
        Map<String, Object> user = currentUser(request, store);
        Map<String, Object> profile = currentRunnerProfile(request, store);
        if (profile == null) {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("nickname", user.get("nickname"));
            data.put("phone", user.get("phone"));
            data.put("status", "NOT_APPLIED");
            data.put("serviceStatus", "OFF");
            return ApiResponse.success(data);
        }
        Map<String, Object> latestApply = latestApply(currentUserId(request));
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", profile.get("id"));
        data.put("runnerNo", profile.get("runnerNo"));
        data.put("nickname", user.get("nickname"));
        data.put("phone", user.get("phone"));
        data.put("realName", latestApply == null ? user.get("nickname") : latestApply.get("realName"));
        data.put("campusId", profile.get("campusId"));
        data.put("serviceStatus", runnerServiceStatus(profile));
        data.put("status", resolveRunnerStatus(currentUserId(request), profile));
        data.put("creditScore", profile.get("creditScore"));
        data.put("totalOrderCount", profile.get("totalOrderCount"));
        data.put("totalIncome", profile.get("totalIncome"));
        data.put("avgRating", profile.get("avgRating"));
        data.put("goodRatingRate", profile.get("goodRatingRate"));
        data.put("lastActiveTime", profile.get("lastActiveTime"));
        return ApiResponse.success(data);
    }

    @PutMapping("/profile/service-status")
    public ApiResponse<Map<String, Object>> updateServiceStatus(HttpServletRequest request, @RequestBody UpdateRunnerServiceStatusRequest body) {
        Map<String, Object> profile = requireApprovedRunner(request);
        profile.put("serviceStatus", "ON".equalsIgnoreCase(body.serviceStatus()) ? 1 : 0);
        profile.put("lastActiveTime", LocalDateTime.now());
        profile.put("updatedTime", LocalDateTime.now());
        store.updateRecord("usr_runner_profile", store.toLong(profile.get("id")), profile);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("serviceStatus", runnerServiceStatus(profile));
        data.put("status", resolveRunnerStatus(currentUserId(request), profile));
        return ApiResponse.success(data);
    }

    @GetMapping("/comments")
    public ApiResponse<List<Map<String, Object>>> comments(HttpServletRequest request) {
        Map<String, Object> profile = currentRunnerProfile(request, store);
        if (profile == null) {
            return ApiResponse.success(List.of());
        }
        Long runnerId = store.toLong(profile.get("id"));
        return ApiResponse.success(store.listTable("afs_comment").stream()
            .filter(item -> Objects.equals(store.toLong(item.get("runnerId")), runnerId))
            .sorted((left, right) -> compareTime(right.get("createdTime"), left.get("createdTime")))
            .map(item -> {
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("id", item.get("id"));
                data.put("orderId", item.get("orderId"));
                data.put("score", item.get("ratingScore"));
                data.put("content", item.get("content"));
                data.put("createdTime", item.get("createdTime"));
                return data;
            })
            .toList());
    }

    private Map<String, Object> zeroIncomeOverview() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("totalIncome", 0D);
        data.put("withdrawable", 0D);
        data.put("frozenAmount", 0D);
        data.put("withdrawnAmount", 0D);
        data.put("pendingWithdrawAmount", 0D);
        data.put("minWithdrawAmount", withdrawMinAmount());
        data.put("orderCount", 0);
        data.put("todayIncome", 0D);
        data.put("serviceStatus", "OFF");
        return data;
    }

    private Map<String, Object> syncRunnerAccount(Long runnerId) {
        Map<String, Object> account = ensureRunnerAccount(runnerId);
        double totalIncome = round(store.toDouble(account.get("totalIncome")));
        double withdrawnAmount = round(store.toDouble(account.get("totalWithdraw")));
        double frozenAmount = frozenIncomeAmount(runnerId);
        double pendingAmount = pendingWithdrawAmount(runnerId);
        double withdrawable = round(Math.max(totalIncome - withdrawnAmount - frozenAmount - pendingAmount, 0D));
        account.put("availableBalance", withdrawable);
        account.put("frozenBalance", frozenAmount);
        account.put("updatedTime", LocalDateTime.now());
        store.updateRecord("usr_runner_account", store.toLong(account.get("id")), account);
        return account;
    }

    private double frozenIncomeAmount(Long runnerId) {
        LocalDateTime releaseTime = LocalDateTime.now().minusDays(7);
        return round(store.listRunnerIncomes().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("runnerId")), runnerId))
            .filter(item -> {
                Long orderId = store.toLong(item.get("orderId"));
                Map<String, Object> order = store.listOrders().stream()
                    .filter(record -> Objects.equals(store.toLong(record.get("id")), orderId))
                    .findFirst()
                    .orElse(null);
                if (order == null) {
                    return false;
                }
                if (!"FINISHED".equals(String.valueOf(order.get("orderStatus")))) {
                    return true;
                }
                LocalDateTime finishTime = store.toLocalDateTime(order.get("finishTime"));
                return finishTime == null || finishTime.isAfter(releaseTime);
            })
            .mapToDouble(item -> store.toDouble(item.get("amount")))
            .sum());
    }

    private double pendingWithdrawAmount(Long runnerId) {
        return round(store.listWithdraws().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("runnerId")), runnerId))
            .filter(item -> {
                Integer status = store.toInt(item.get("status"));
                return status == null || status == 0 || status == 1;
            })
            .mapToDouble(item -> store.toDouble(item.get("amount")))
            .sum());
    }

    private double withdrawMinAmount() {
        return round(store.listSystemParams().stream()
            .filter(item -> Objects.equals(String.valueOf(item.get("paramKey")), "withdraw.min.amount"))
            .map(item -> store.toDouble(item.get("paramValue")))
            .findFirst()
            .orElse(10D));
    }

    private String withdrawStatusText(Integer status) {
        if (status == null || status == 0) {
            return "审核中";
        }
        if (status == 1) {
            return "处理中";
        }
        if (status == 2) {
            return "已驳回";
        }
        if (status == 3) {
            return "已到账";
        }
        return "处理中";
    }

    private Map<String, Object> requireApprovedRunner(HttpServletRequest request) {
        Map<String, Object> profile = requireRunnerProfile(request, store);
        if (store.toInt(profile.get("authStatus")) != 1 || store.toInt(profile.get("status")) != 1) {
            throw new BizException("当前账号尚未通过跑腿员审核");
        }
        return profile;
    }

    private void ensureRunnerCanTakeOrders(Map<String, Object> profile) {
        if (store.toInt(profile.get("serviceStatus")) != 1) {
            throw new BizException("你当前处于暂停接单状态");
        }
        int currentProcessing = processingOrderCount(store.toLong(profile.get("id")));
        int maxProcessing = store.toInt(profile.get("maxProcessingCount")) == null ? 3 : store.toInt(profile.get("maxProcessingCount"));
        if (currentProcessing >= maxProcessing) {
            throw new BizException("当前进行中的订单已达上限");
        }
    }

    private int processingOrderCount(Long runnerId) {
        return (int) store.listOrders().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("runnerId")), runnerId))
            .filter(item -> List.of("ACCEPTED", "IN_PROGRESS", "WAIT_CONFIRM", "AFTER_SALE").contains(String.valueOf(item.get("orderStatus"))))
            .count();
    }

    private List<Map<String, Object>> availableHallOrders(Map<String, Object> profile) {
        Long campusId = store.toLong(profile.get("campusId"));
        return store.listOrders().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("campusId")), campusId))
            .filter(item -> store.toInt(item.get("payStatus")) == 1)
            .filter(item -> item.get("runnerId") == null)
            .filter(item -> "WAIT_ACCEPT".equals(String.valueOf(item.get("orderStatus"))))
            .sorted(orderTimeComparator())
            .toList();
    }

    private boolean canViewHallOrder(Map<String, Object> profile, Map<String, Object> order) {
        return Objects.equals(store.toLong(order.get("campusId")), store.toLong(profile.get("campusId")))
            && store.toInt(order.get("payStatus")) == 1
            && order.get("runnerId") == null
            && "WAIT_ACCEPT".equals(String.valueOf(order.get("orderStatus")));
    }

    private void appendOrderLog(Long orderId,
                                String fromStatus,
                                String toStatus,
                                Map<String, Object> profile,
                                String remark,
                                String proofImg) {
        Map<String, Object> user = store.listUsers().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("id")), store.toLong(profile.get("userId"))))
            .findFirst()
            .orElse(null);
        store.insertRecord("ord_order_log", store.record(
            "orderId", orderId,
            "fromStatus", fromStatus,
            "toStatus", toStatus,
            "operRole", "runner",
            "operUserId", profile.get("id"),
            "operUserName", user == null ? profile.get("runnerNo") : user.get("nickname"),
            "remark", remark,
            "proofImg", proofImg,
            "createdTime", LocalDateTime.now()
        ));
    }

    private void ensureStatus(String currentStatus, List<String> allowed, String message) {
        if (!allowed.contains(currentStatus)) {
            throw new BizException(message);
        }
    }

    private String resolveRunnerStatus(Long userId, Map<String, Object> profile) {
        if (profile != null && store.toInt(profile.get("authStatus")) == 1) {
            return "APPROVED";
        }
        Map<String, Object> apply = latestApply(userId);
        if (apply == null) {
            return "NOT_APPLIED";
        }
        return switch (store.toInt(apply.get("status"))) {
            case 1 -> "APPROVED";
            case 2 -> "REJECTED";
            default -> "PENDING";
        };
    }

    private Map<String, Object> latestApply(Long userId) {
        return store.listRunnerApplies().stream()
            .filter(item -> !Integer.valueOf(1).equals(store.toInt(item.get("deleted"))))
            .filter(item -> Objects.equals(store.toLong(item.get("userId")), userId))
            .max((left, right) -> compareTime(left.get("createdTime"), right.get("createdTime")))
            .orElse(null);
    }

    private Map<String, Object> ensureRunnerAccount(Long runnerId) {
        Map<String, Object> account = store.listRunnerAccounts().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("runnerId")), runnerId))
            .findFirst()
            .orElse(null);
        if (account != null) {
            return account;
        }
        LocalDateTime now = LocalDateTime.now();
        return store.insertRecord("usr_runner_account", store.record(
            "runnerId", runnerId,
            "availableBalance", 0D,
            "frozenBalance", 0D,
            "totalIncome", 0D,
            "totalWithdraw", 0D,
            "status", 1,
            "createdTime", now,
            "updatedTime", now
        ));
    }

    private String runnerServiceStatus(Map<String, Object> profile) {
        return profile != null && store.toInt(profile.get("serviceStatus")) == 1 ? "ON" : "OFF";
    }

    private Map<String, Object> applyDetailData(Map<String, Object> apply, Map<String, Object> profile) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", apply.get("id"));
        data.put("realName", apply.get("realName"));
        data.put("phone", apply.get("phone"));
        data.put("studentNo", apply.get("studentNo"));
        data.put("campusId", apply.get("campusId"));
        data.put("status", resolveRunnerStatus(store.toLong(apply.get("userId")), profile));
        data.put("serviceStatus", runnerServiceStatus(profile));
        data.put("runnerNo", profile == null ? null : profile.get("runnerNo"));
        data.put("auditTime", apply.get("auditTime"));
        return data;
    }

    private Comparator<Map<String, Object>> orderTimeComparator() {
        return (left, right) -> compareTime(right.get("createdTime"), left.get("createdTime"));
    }

    private int compareTime(Object left, Object right) {
        LocalDateTime leftTime = store.toLocalDateTime(left);
        LocalDateTime rightTime = store.toLocalDateTime(right);
        if (leftTime == null && rightTime == null) {
            return 0;
        }
        if (leftTime == null) {
            return -1;
        }
        if (rightTime == null) {
            return 1;
        }
        return leftTime.compareTo(rightTime);
    }

    private Map<String, Object> miniRunnerOrder(Map<String, Object> raw) {
        Map<String, Object> order = store.enrichOrder(raw);
        Map<String, Object> serviceType = store.listServiceTypes().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("id")), store.toLong(order.get("serviceTypeId"))))
            .findFirst()
            .orElse(null);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", order.get("id"));
        data.put("orderNo", order.get("orderNo"));
        data.put("serviceType", order.get("bizType"));
        data.put("serviceTypeName", serviceType == null ? order.get("bizType") : serviceType.get("serviceName"));
        data.put("title", (serviceType == null ? "校园跑腿" : serviceType.get("serviceName")) + " · " + order.get("pickupAddress"));
        data.put("status", order.get("orderStatus"));
        data.put("pickupAddress", order.get("pickupAddress"));
        data.put("deliveryAddress", order.get("deliveryAddress"));
        data.put("payAmount", order.get("payAmount"));
        data.put("runnerIncomeAmount", order.get("runnerIncomeAmount"));
        data.put("createdTime", order.get("createdTime"));
        data.put("remark", order.get("remark"));
        data.put("userNickname", order.get("userNickname"));
        data.put("userPhone", order.get("userPhone"));
        return data;
    }

    private Map<String, Object> miniRunnerOrderDetail(Map<String, Object> raw) {
        Map<String, Object> order = store.enrichOrder(raw);
        Map<String, Object> data = new LinkedHashMap<>(miniRunnerOrder(order));
        data.put("extension", order.get("extension"));
        data.put("runnerId", order.get("runnerId"));
        data.put("runnerName", order.get("runnerName"));
        data.put("runnerPhone", order.get("runnerPhone"));
        data.put("expectTime", order.get("expectTime"));
        data.put("acceptTime", order.get("acceptTime"));
        data.put("pickupTime", order.get("pickupTime"));
        data.put("deliveryTime", order.get("deliveryTime"));
        data.put("logs", store.orderLogsByOrderId(store.toLong(order.get("id"))).stream().map(item -> {
            Map<String, Object> log = new LinkedHashMap<>();
            log.put("id", item.get("id"));
            log.put("title", item.get("remark") == null ? item.get("toStatus") : item.get("remark"));
            log.put("toStatus", item.get("toStatus"));
            log.put("proofImg", item.get("proofImg"));
            log.put("time", item.get("createdTime"));
            return log;
        }).toList());
        return data;
    }

    private double round(double value) {
        return Math.round(value * 100D) / 100D;
    }

    private boolean blank(String value) {
        return value == null || value.isBlank();
    }

    public record ApplyRunnerRequest(@NotBlank(message = "真实姓名不能为空") String realName,
                                     @NotBlank(message = "手机号不能为空") String phone,
                                     @NotBlank(message = "身份证号不能为空") String idCard,
                                     String studentNo,
                                     Long campusId,
                                     String avatarImg,
                                     String studentCardImg) {
    }

    public record RunnerOrderActionRequest(String proofImg, String remark) {
    }

    public record RunnerWithdrawRequest(Double amount) {
    }

    public record UpdateRunnerServiceStatusRequest(String serviceStatus) {
    }
}

