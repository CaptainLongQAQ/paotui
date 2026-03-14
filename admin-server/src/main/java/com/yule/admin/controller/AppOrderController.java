package com.yule.admin.controller;

import com.yule.admin.common.ApiResponse;
import com.yule.admin.common.BizException;
import com.yule.admin.service.PointLotteryService;
import com.yule.admin.store.InMemoryDataStore;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/app")
@Validated
public class AppOrderController extends BaseAppController {

    private final InMemoryDataStore store;
    private final PointLotteryService pointLotteryService;

    public AppOrderController(InMemoryDataStore store, PointLotteryService pointLotteryService) {
        this.store = store;
        this.pointLotteryService = pointLotteryService;
    }

    @GetMapping("/order/create-config")
    public ApiResponse<Map<String, Object>> createConfig(HttpServletRequest request) {
        requireSchoolCampusSelected(request, store);
        return ApiResponse.success(Map.of(
            "addresses", store.listUserAddresses().stream().filter(item -> Objects.equals(store.toLong(item.get("userId")), currentUserId(request))).map(this::miniAddress).toList(),
            "serviceTypes", store.listServiceTypes().stream().filter(item -> active(item, store)).map(this::miniServiceType).toList()
        ));
    }

    @PostMapping("/order/calc-fee")
    public ApiResponse<Map<String, Object>> calcFee(HttpServletRequest request, @RequestBody CalcFeeRequest body) {
        requireSchoolCampusSelected(request, store);
        return ApiResponse.success(calcFeeData(currentUser(request, store), body));
    }

    @PostMapping("/order/express")
    public ApiResponse<Map<String, Object>> createExpress(HttpServletRequest request, @RequestBody CreateOrderRequest body) {
        return ApiResponse.success(createOrder(request, "express", body));
    }

    @PostMapping("/order/takeout")
    public ApiResponse<Map<String, Object>> createTakeout(HttpServletRequest request, @RequestBody CreateOrderRequest body) {
        return ApiResponse.success(createOrder(request, "takeout", body));
    }

    @PostMapping("/order/buy")
    public ApiResponse<Map<String, Object>> createBuy(HttpServletRequest request, @RequestBody CreateOrderRequest body) {
        return ApiResponse.success(createOrder(request, "buy", body));
    }

    @PostMapping("/order/delivery")
    public ApiResponse<Map<String, Object>> createDelivery(HttpServletRequest request, @RequestBody CreateOrderRequest body) {
        return ApiResponse.success(createOrder(request, "delivery", body));
    }

    @PostMapping("/order/custom")
    public ApiResponse<Map<String, Object>> createCustom(HttpServletRequest request, @RequestBody CreateOrderRequest body) {
        return ApiResponse.success(createOrder(request, "custom", body));
    }

    @GetMapping("/order/my")
    public ApiResponse<List<Map<String, Object>>> myOrders(HttpServletRequest request,
                                                           @RequestParam(defaultValue = "ALL") String status) {
        return ApiResponse.success(store.listOrders().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("userId")), currentUserId(request)))
            .filter(item -> !Integer.valueOf(1).equals(store.toInt(item.get("deleted"))))
            .filter(item -> "ALL".equalsIgnoreCase(status) || status.equalsIgnoreCase(String.valueOf(item.get("orderStatus"))))
            .sorted((a, b) -> store.toLocalDateTime(b.get("createdTime")).compareTo(store.toLocalDateTime(a.get("createdTime"))))
            .map(this::miniOrder)
            .toList());
    }

    @GetMapping("/order/{orderId}")
    public ApiResponse<Map<String, Object>> orderDetail(HttpServletRequest request, @PathVariable Long orderId) {
        return ApiResponse.success(miniOrderDetail(ownedOrder(orderId, currentUserId(request))));
    }

    @GetMapping("/order/{orderId}/logs")
    public ApiResponse<List<Map<String, Object>>> orderLogs(HttpServletRequest request, @PathVariable Long orderId) {
        ownedOrder(orderId, currentUserId(request));
        return ApiResponse.success(store.orderLogsByOrderId(orderId).stream().map(this::miniOrderLog).toList());
    }

    @GetMapping("/order/{orderId}/runner-contact")
    public ApiResponse<Map<String, Object>> runnerContact(HttpServletRequest request, @PathVariable Long orderId) {
        Map<String, Object> order = ownedOrder(orderId, currentUserId(request));
        return ApiResponse.success(Map.of("runnerName", order.getOrDefault("runnerName", "待接单"), "runnerPhone", order.getOrDefault("runnerPhone", "")));
    }

    @PostMapping("/order/{orderId}/cancel")
    public ApiResponse<Void> cancelOrder(HttpServletRequest request, @PathVariable Long orderId) {
        Map<String, Object> order = ownedOrderForUpdate(orderId, currentUserId(request));
        if (!List.of("WAIT_PAY", "WAIT_ACCEPT", "ACCEPTED").contains(String.valueOf(order.get("orderStatus")))) {
            throw new BizException("当前订单状态不允许取消");
        }
        updateOrderStatus(order, "CANCELED", "user", currentUserId(request), String.valueOf(currentUser(request, store).get("nickname")), "用户取消订单", null);
        order.put("cancelTime", LocalDateTime.now());
        order.put("cancelType", "user");
        order.put("cancelReason", "用户主动取消");
        store.updateRecord("ord_order", store.toLong(order.get("id")), order);
        return ApiResponse.success(null);
    }

    @PostMapping("/order/{orderId}/confirm")
    public ApiResponse<Void> confirmOrder(HttpServletRequest request, @PathVariable Long orderId) {
        Map<String, Object> order = ownedOrderForUpdate(orderId, currentUserId(request));
        if (!List.of("WAIT_CONFIRM", "IN_PROGRESS").contains(String.valueOf(order.get("orderStatus")))) {
            throw new BizException("当前订单状态不允许确认完成");
        }
        updateOrderStatus(order, "FINISHED", "user", currentUserId(request), String.valueOf(currentUser(request, store).get("nickname")), "用户确认完成", null);
        order.put("finishTime", LocalDateTime.now());
        store.updateRecord("ord_order", store.toLong(order.get("id")), order);
        settleRunnerIncome(order);
        int finishReward = pointLotteryService.intRule("point.order.finish", 10);
        if (finishReward > 0) {
            pointLotteryService.awardPoints(
                currentUserId(request),
                currentSchoolId(request, store),
                currentCampusId(request, store),
                finishReward,
                "ORDER_FINISH",
                String.valueOf(orderId),
                "订单完成奖励积分"
            );
        }
        return ApiResponse.success(null);
    }

    @PostMapping("/order/{orderId}/recreate")
    public ApiResponse<Map<String, Object>> recreateOrder(HttpServletRequest request, @PathVariable Long orderId) {
        Map<String, Object> order = ownedOrder(orderId, currentUserId(request));
        return ApiResponse.success(Map.of(
            "bizType", order.get("bizType"),
            "pickupAddress", order.get("pickupAddress"),
            "deliveryAddress", order.get("deliveryAddress"),
            "remark", order.get("remark"),
            "weight", order.get("goodsWeight"),
            "extension", order.get("extension")
        ));
    }

    @PostMapping("/pay/create")
    public ApiResponse<Map<String, Object>> payCreate(HttpServletRequest request, @RequestBody PayCreateRequest body) {
        Map<String, Object> order = ownedOrderForUpdate(body.orderId(), currentUserId(request));
        if (store.toInt(order.get("payStatus")) == 1) {
            return ApiResponse.success(Map.of("paid", true, "orderId", body.orderId()));
        }
        order.put("payStatus", 1);
        order.put("updatedTime", LocalDateTime.now());
        store.updateRecord("ord_order", body.orderId(), order);
        store.insertRecord("pay_payment", store.record(
            "orderId", body.orderId(),
            "orderNo", order.get("orderNo"),
            "payNo", store.nextCode("PAY"),
            "payChannel", body.payChannel() == null || body.payChannel().isBlank() ? "wechat" : body.payChannel(),
            "transactionNo", store.nextCode("TXN"),
            "payAmount", order.get("payAmount"),
            "payStatus", 1,
            "payTime", LocalDateTime.now(),
            "notifyTime", LocalDateTime.now(),
            "createdTime", LocalDateTime.now(),
            "updatedTime", LocalDateTime.now()
        ));
        markCouponUsed(currentUserId(request), body.orderId(), store.toDouble(order.get("discountAmount")));
        updateOrderStatus(order, "WAIT_ACCEPT", "user", currentUserId(request), String.valueOf(currentUser(request, store).get("nickname")), "订单支付成功", null);
        int payReward = pointLotteryService.intRule("point.order.pay", 0);
        if (payReward > 0) {
            pointLotteryService.awardPoints(
                currentUserId(request),
                currentSchoolId(request, store),
                currentCampusId(request, store),
                payReward,
                "ORDER_PAY",
                String.valueOf(body.orderId()),
                "订单支付奖励积分"
            );
        }
        return ApiResponse.success(Map.of("paid", true, "orderId", body.orderId()));
    }

    @GetMapping("/pay/result/{orderId}")
    public ApiResponse<Map<String, Object>> payResult(HttpServletRequest request, @PathVariable Long orderId) {
        Map<String, Object> order = ownedOrder(orderId, currentUserId(request));
        return ApiResponse.success(Map.of("orderId", orderId, "paid", store.toInt(order.get("payStatus")) == 1, "payStatus", order.get("payStatus"), "orderStatus", order.get("orderStatus")));
    }

    @PostMapping("/pay/cancel-unpaid/{orderId}")
    public ApiResponse<Void> cancelUnpaid(HttpServletRequest request, @PathVariable Long orderId) {
        Map<String, Object> order = ownedOrder(orderId, currentUserId(request));
        if (store.toInt(order.get("payStatus")) == 1) throw new BizException("订单已支付，不能取消未支付订单");
        return cancelOrder(request, orderId);
    }

    @PostMapping("/comment")
    public ApiResponse<Void> comment(HttpServletRequest request, @RequestBody CommentRequest body) {
        Map<String, Object> order = ownedOrder(body.orderId(), currentUserId(request));
        if (!"FINISHED".equals(String.valueOf(order.get("orderStatus")))) throw new BizException("订单完成后才能评价");
        store.insertRecord("afs_comment", store.record(
            "orderId", body.orderId(),
            "userId", currentUserId(request),
            "runnerId", order.get("runnerId"),
            "ratingScore", body.score(),
            "content", body.content(),
            "imgUrls", body.imgUrls(),
            "isAnonymous", body.anonymous() ? 1 : 0,
            "isAppend", 0,
            "status", 1,
            "createdTime", LocalDateTime.now(),
            "updatedTime", LocalDateTime.now()
        ));
        return ApiResponse.success(null);
    }

    @GetMapping("/comment/my")
    public ApiResponse<List<Map<String, Object>>> myComments(HttpServletRequest request) {
        return ApiResponse.success(store.listTable("afs_comment").stream()
            .filter(item -> Objects.equals(store.toLong(item.get("userId")), currentUserId(request)))
            .map(item -> Map.of("id", item.get("id"), "orderId", item.get("orderId"), "score", item.get("ratingScore"), "content", item.get("content"), "createdTime", item.get("createdTime")))
            .toList());
    }

    @PostMapping("/complaint")
    public ApiResponse<Map<String, Object>> complaint(HttpServletRequest request, @RequestBody ComplaintRequest body) {
        Map<String, Object> order = ownedOrder(body.orderId(), currentUserId(request));
        Map<String, Object> complaint = store.insertRecord("afs_complaint", store.record(
            "complaintNo", store.nextCode("CP"),
            "orderId", body.orderId(),
            "userId", currentUserId(request),
            "runnerId", order.get("runnerId"),
            "complaintType", body.type() == null || body.type().isBlank() ? "其他" : body.type(),
            "complaintContent", body.reason(),
            "complaintImg", body.imgUrls(),
            "status", 0,
            "responsibilityType", null,
            "resultDesc", null,
            "compensationAmount", 0D,
            "refundAmount", 0D,
            "handlerAdminId", null,
            "handleTime", null,
            "createdTime", LocalDateTime.now(),
            "updatedTime", LocalDateTime.now()
        ));
        store.insertRecord("afs_complaint_log", store.record(
            "complaintId", complaint.get("id"),
            "operRole", "user",
            "operUserId", currentUserId(request),
            "content", body.reason(),
            "attachment", body.imgUrls(),
            "createdTime", LocalDateTime.now()
        ));
        updateOrderStatus(order, "AFTER_SALE", "user", currentUserId(request), String.valueOf(currentUser(request, store).get("nickname")), "用户发起售后投诉", null);
        return ApiResponse.success(miniComplaint(complaint));
    }

    @GetMapping("/complaint/my")
    public ApiResponse<List<Map<String, Object>>> myComplaints(HttpServletRequest request) {
        return ApiResponse.success(store.listComplaints().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("userId")), currentUserId(request)))
            .map(this::miniComplaint)
            .toList());
    }

    @GetMapping("/complaint/{id}")
    public ApiResponse<Map<String, Object>> complaintDetail(HttpServletRequest request, @PathVariable Long id) {
        Map<String, Object> complaint = store.getById("afs_complaint", id, "售后单");
        if (!Objects.equals(store.toLong(complaint.get("userId")), currentUserId(request))) throw new BizException(403, "无权查看该售后单");
        return ApiResponse.success(Map.of(
            "id", complaint.get("id"),
            "complaintNo", complaint.get("complaintNo"),
            "orderId", complaint.get("orderId"),
            "type", complaint.get("complaintType"),
            "reason", complaint.get("complaintContent"),
            "status", complaint.get("status"),
            "resultDesc", complaint.get("resultDesc"),
            "logs", store.complaintLogsByComplaintId(id),
            "createdTime", complaint.get("createdTime")
        ));
    }

    private Map<String, Object> createOrder(HttpServletRequest request, String bizType, CreateOrderRequest body) {
        Map<String, Object> user = currentUser(request, store);
        requireSchoolCampusSelected(request, store);
        Map<String, Object> serviceType = serviceTypeByBizType(store, bizType);
        Map<String, Object> fee = calcFeeData(user, new CalcFeeRequest(bizType, body.weight(), body.isUrgent(), body.isNight(), body.couponAmount(), body.baseFee(), body.urgentFee()));
        Map<String, Object> order = store.insertRecord("ord_order", store.record(
            "orderNo", store.nextCode("ORD"),
            "userId", currentUserId(request),
            "runnerId", null,
            "campusId", user.get("campusId"),
            "serviceTypeId", serviceType.get("id"),
            "bizType", normalizeBizType(bizType),
            "orderStatus", "WAIT_PAY",
            "payStatus", 0,
            "dispatchMode", "grab",
            "pickupBuildingId", null,
            "pickupAddress", body.pickupAddress(),
            "pickupContactName", "待联系",
            "pickupContactPhone", String.valueOf(user.get("phone")),
            "deliveryBuildingId", null,
            "deliveryAddress", body.deliveryAddress(),
            "deliveryContactName", user.get("nickname"),
            "deliveryContactPhone", user.get("phone"),
            "expectTime", LocalDateTime.now().plusHours(1),
            "isUrgent", body.isUrgent() ? 1 : 0,
            "remark", body.remark(),
            "goodsCount", 1,
            "goodsWeight", body.weight() == null ? 1D : body.weight(),
            "goodsAmount", body.budgetAmount() == null ? 0D : body.budgetAmount(),
            "baseFee", fee.get("baseFee"),
            "extraFee", sumMoney(fee.get("urgentFee"), fee.get("nightFee"), fee.get("weightFee")),
            "discountAmount", fee.get("couponAmount"),
            "payAmount", fee.get("totalAmount"),
            "runnerIncomeAmount", round(store.toDouble(fee.get("totalAmount")) * 0.6),
            "platformCommissionAmount", round(store.toDouble(fee.get("totalAmount")) * 0.4),
            "acceptTime", null,
            "pickupTime", null,
            "deliveryTime", null,
            "finishTime", null,
            "cancelTime", null,
            "cancelType", null,
            "cancelReason", null,
            "autoConfirmTime", LocalDateTime.now().plusDays(1),
            "createdTime", LocalDateTime.now(),
            "updatedTime", LocalDateTime.now(),
            "deleted", 0
        ));
        insertOrderExtension(store.toLong(order.get("id")), normalizeBizType(bizType), body);
        store.insertRecord("ord_order_log", store.record(
            "orderId", order.get("id"),
            "fromStatus", null,
            "toStatus", "WAIT_PAY",
            "operRole", "user",
            "operUserId", currentUserId(request),
            "operUserName", user.get("nickname"),
            "remark", "提交订单，待支付",
            "proofImg", null,
            "createdTime", LocalDateTime.now()
        ));
        return miniOrderDetail(store.enrichOrder(store.getById("ord_order", store.toLong(order.get("id")), "订单")));
    }

    private void insertOrderExtension(Long orderId, String bizType, CreateOrderRequest body) {
        switch (bizType) {
            case "express" -> store.insertRecord("ord_order_express", store.record("orderId", orderId, "courierCompany", "待确认", "stationName", body.pickupAddress(), "pickupCode", body.pickupCode() == null ? "待补充" : body.pickupCode(), "packageCount", 1, "packageSize", "中件", "isPaidAdvance", 0, "advanceAmount", 0D, "createdTime", LocalDateTime.now(), "updatedTime", LocalDateTime.now()));
            case "takeout" -> store.insertRecord("ord_order_takeout", store.record("orderId", orderId, "merchantName", body.goodsDesc() == null || body.goodsDesc().isBlank() ? "校内商家" : body.goodsDesc(), "pickupPoint", body.pickupAddress(), "mealCode", body.pickupCode(), "estimatedReadyTime", LocalDateTime.now().plusMinutes(20), "isPaid", 1, "createdTime", LocalDateTime.now(), "updatedTime", LocalDateTime.now()));
            case "buy" -> store.insertRecord("ord_order_buy", store.record("orderId", orderId, "goodsListText", body.goodsDesc() == null || body.goodsDesc().isBlank() ? "代买商品" : body.goodsDesc(), "budgetAmount", body.budgetAmount() == null ? 20D : body.budgetAmount(), "purchasePlace", body.pickupAddress(), "allowSubstitute", 1, "receiptImg", null, "createdTime", LocalDateTime.now(), "updatedTime", LocalDateTime.now()));
            case "delivery" -> store.insertRecord("ord_order_delivery", store.record("orderId", orderId, "goodsName", body.goodsDesc() == null || body.goodsDesc().isBlank() ? "待送物品" : body.goodsDesc(), "goodsType", "日常用品", "isFragile", 0, "estimatedWeight", body.weight() == null ? 1D : body.weight(), "handoverMode", "当面交接", "createdTime", LocalDateTime.now(), "updatedTime", LocalDateTime.now()));
            case "custom" -> store.insertRecord("ord_order_custom", store.record("orderId", orderId, "customDesc", body.goodsDesc() == null || body.goodsDesc().isBlank() ? body.remark() : body.goodsDesc(), "budgetAmount", body.budgetAmount() == null ? 10D : body.budgetAmount(), "expectedFinishTime", LocalDateTime.now().plusHours(2), "auditStatus", 1, "rejectReason", null, "createdTime", LocalDateTime.now(), "updatedTime", LocalDateTime.now()));
            default -> throw new BizException("不支持的订单类型");
        }
    }

    private Map<String, Object> calcFeeData(Map<String, Object> user, CalcFeeRequest body) {
        serviceTypeByBizType(store, body.serviceType());
        double baseFee = body.baseFee() == null ? 5D : body.baseFee();
        double urgentFee = body.isUrgent() ? (body.urgentFee() == null ? 2D : body.urgentFee()) : 0D;
        double nightFee = body.isNight() ? 2D : 0D;
        double weight = body.weight() == null ? 0D : body.weight();
        double weightFee = weight > 5D ? 2D : 0D;
        double couponAmount = body.couponAmount() == null ? 0D : body.couponAmount();
        double total = Math.max(baseFee + urgentFee + nightFee + weightFee - couponAmount, 0D);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("baseFee", round(baseFee));
        data.put("urgentFee", round(urgentFee));
        data.put("nightFee", round(nightFee));
        data.put("weightFee", round(weightFee));
        data.put("couponAmount", round(couponAmount));
        data.put("totalAmount", round(total));
        return data;
    }

    private void updateOrderStatus(Map<String, Object> order, String newStatus, String operRole, Long operUserId, String operUserName, String remark, String proofImg) {
        String fromStatus = String.valueOf(order.get("orderStatus"));
        order.put("orderStatus", newStatus);
        order.put("updatedTime", LocalDateTime.now());
        store.updateRecord("ord_order", store.toLong(order.get("id")), order);
        store.insertRecord("ord_order_log", store.record("orderId", order.get("id"), "fromStatus", fromStatus, "toStatus", newStatus, "operRole", operRole, "operUserId", operUserId, "operUserName", operUserName, "remark", remark, "proofImg", proofImg, "createdTime", LocalDateTime.now()));
    }

    private void settleRunnerIncome(Map<String, Object> order) {
        Long runnerId = store.toLong(order.get("runnerId"));
        if (runnerId == null) return;
        boolean exists = store.listRunnerIncomes().stream().anyMatch(item -> Objects.equals(store.toLong(item.get("orderId")), store.toLong(order.get("id"))));
        if (exists) return;
        double incomeAmount = store.toDouble(order.get("runnerIncomeAmount"));
        Map<String, Object> account = store.listRunnerAccounts().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("runnerId")), runnerId))
            .findFirst()
            .orElse(null);
        if (account == null) {
            account = store.insertRecord("usr_runner_account", store.record(
                "runnerId", runnerId,
                "availableBalance", 0D,
                "frozenBalance", 0D,
                "totalIncome", 0D,
                "totalWithdraw", 0D,
                "status", 1,
                "createdTime", LocalDateTime.now(),
                "updatedTime", LocalDateTime.now()
            ));
        }
        double before = store.toDouble(account.get("availableBalance")) + store.toDouble(account.get("frozenBalance"));
        double after = before + incomeAmount;
        store.insertRecord("usr_runner_income", store.record("runnerId", runnerId, "orderId", order.get("id"), "incomeType", "订单结算", "amount", incomeAmount, "balanceBefore", before, "balanceAfter", after, "remark", "订单完成后进入冻结收益，7天后解冻", "createdTime", LocalDateTime.now()));
        account.put("frozenBalance", round(store.toDouble(account.get("frozenBalance")) + incomeAmount));
        account.put("totalIncome", round(store.toDouble(account.get("totalIncome")) + incomeAmount));
        account.put("updatedTime", LocalDateTime.now());
        store.updateRecord("usr_runner_account", store.toLong(account.get("id")), account);
    }

    private void markCouponUsed(Long userId, Long orderId, double discountAmount) {
        if (discountAmount <= 0) return;
        Map<String, Object> coupon = store.listTable("mkt_user_coupon").stream().filter(item -> Objects.equals(store.toLong(item.get("userId")), userId)).filter(item -> store.toInt(item.get("status")) == 0).findFirst().orElse(null);
        if (coupon == null) return;
        coupon.put("status", 1);
        coupon.put("useTime", LocalDateTime.now());
        coupon.put("orderId", orderId);
        coupon.put("updatedTime", LocalDateTime.now());
        store.updateRecord("mkt_user_coupon", store.toLong(coupon.get("id")), coupon);
    }

    private Map<String, Object> ownedOrder(Long orderId, Long userId) {
        Map<String, Object> order = store.enrichOrder(store.getById("ord_order", orderId, "订单"));
        if (!Objects.equals(store.toLong(order.get("userId")), userId)) throw new BizException(403, "无权访问该订单");
        return order;
    }

    private Map<String, Object> ownedOrderForUpdate(Long orderId, Long userId) {
        Map<String, Object> order = store.getById("ord_order", orderId, "订单");
        if (!Objects.equals(store.toLong(order.get("userId")), userId)) throw new BizException(403, "无权访问该订单");
        return order;
    }

    private Map<String, Object> miniOrder(Map<String, Object> raw) {
        Map<String, Object> order = store.enrichOrder(raw);
        Map<String, Object> serviceType = store.listServiceTypes().stream().filter(item -> Objects.equals(store.toLong(item.get("id")), store.toLong(order.get("serviceTypeId")))).findFirst().orElse(null);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", order.get("id"));
        result.put("orderNo", order.get("orderNo"));
        result.put("serviceType", order.get("bizType"));
        result.put("serviceTypeName", serviceType == null ? order.get("bizType") : serviceType.get("serviceName"));
        result.put("title", (serviceType == null ? "校园服务" : serviceType.get("serviceName")) + " · " + order.get("pickupAddress"));
        result.put("pickupAddress", order.get("pickupAddress"));
        result.put("deliveryAddress", order.get("deliveryAddress"));
        result.put("remark", order.get("remark"));
        result.put("payAmount", order.get("payAmount"));
        result.put("price", order.get("payAmount"));
        result.put("couponAmount", order.get("discountAmount"));
        result.put("status", order.get("orderStatus"));
        result.put("payStatus", order.get("payStatus"));
        result.put("createdTime", order.get("createdTime"));
        result.put("runnerId", order.get("runnerId"));
        result.put("runnerName", order.get("runnerName"));
        result.put("runnerPhone", order.get("runnerPhone"));
        result.put("extension", order.get("extension"));
        return result;
    }

    private Map<String, Object> miniOrderDetail(Map<String, Object> order) {
        Map<String, Object> data = new LinkedHashMap<>(miniOrder(order));
        data.put("expectTime", order.get("expectTime"));
        data.put("goodsWeight", order.get("goodsWeight"));
        data.put("baseFee", order.get("baseFee"));
        data.put("extraFee", order.get("extraFee"));
        data.put("discountAmount", order.get("discountAmount"));
        data.put("runnerIncomeAmount", order.get("runnerIncomeAmount"));
        data.put("platformCommissionAmount", order.get("platformCommissionAmount"));
        return data;
    }

    private Map<String, Object> miniOrderLog(Map<String, Object> item) {
        return Map.of("id", item.get("id"), "title", item.get("remark") == null ? item.get("toStatus") : item.get("remark"), "time", item.get("createdTime"), "toStatus", item.get("toStatus"));
    }

    private Map<String, Object> miniComplaint(Map<String, Object> item) {
        return Map.of("id", item.get("id"), "complaintNo", item.get("complaintNo"), "orderId", item.get("orderId"), "type", item.get("complaintType"), "reason", item.get("complaintContent"), "status", item.get("status"), "resultDesc", item.get("resultDesc"), "createdTime", item.get("createdTime"));
    }

    private Map<String, Object> miniAddress(Map<String, Object> item) {
        return Map.of("id", item.get("id"), "name", item.get("contactName"), "phone", item.get("contactPhone"), "campusId", item.get("campusId"), "detail", item.get("detailAddress"), "isDefault", store.toInt(item.get("isDefault")) == 1);
    }

    private Map<String, Object> miniServiceType(Map<String, Object> item) {
        String icon = "服";
        return Map.of("id", item.get("id"), "key", String.valueOf(item.get("serviceCode")).toLowerCase(), "name", item.get("serviceName"), "icon", icon, "iconText", icon, "desc", item.get("description") == null ? "校园即时服务" : item.get("description"));
    }

    private double sumMoney(Object... values) {
        double sum = 0D;
        for (Object value : values) sum += store.toDouble(value);
        return round(sum);
    }

    private double round(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    public record CalcFeeRequest(String serviceType, Double weight, boolean isUrgent, boolean isNight, Double couponAmount, Double baseFee, Double urgentFee) {
    }

    public record CreateOrderRequest(@NotBlank(message = "取件地址不能为空") String pickupAddress,
                                     @NotBlank(message = "送达地址不能为空") String deliveryAddress,
                                     String pickupCode,
                                     String goodsDesc,
                                     Double weight,
                                     String remark,
                                     boolean isUrgent,
                                     boolean isNight,
                                     Double couponAmount,
                                     Double budgetAmount,
                                     Double baseFee,
                                     Double urgentFee) {
    }

    public record PayCreateRequest(Long orderId, String payChannel) {
    }

    public record CommentRequest(Long orderId, Integer score, String content, String imgUrls, boolean anonymous) {
    }

    public record ComplaintRequest(Long orderId, String type, String reason, String imgUrls) {
    }
}
