package com.yule.admin.service.order.impl;

import com.yule.admin.common.BizException;
import com.yule.admin.dto.order.app.AppOrderCalcFeeRequestDTO;
import com.yule.admin.dto.order.app.AppOrderCommentRequestDTO;
import com.yule.admin.dto.order.app.AppOrderComplaintRequestDTO;
import com.yule.admin.dto.order.app.AppOrderCreateRequestDTO;
import com.yule.admin.dto.order.app.AppOrderPayCreateRequestDTO;
import com.yule.admin.mapper.order.AppOrderMapper;
import com.yule.admin.security.AppSession;
import com.yule.admin.service.PointLotteryService;
import com.yule.admin.service.order.AppOrderService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Service;

@Service
public class AppOrderServiceImpl implements AppOrderService {

    private final AppOrderMapper mapper;
    private final PointLotteryService pointLotteryService;

    public AppOrderServiceImpl(AppOrderMapper mapper, PointLotteryService pointLotteryService) {
        this.mapper = mapper;
        this.pointLotteryService = pointLotteryService;
    }

    @Override
    public Map<String, Object> createConfig(AppSession session) {
        requireSchoolCampusSelected(session);
        return Map.of(
            "addresses", mapper.listUserAddresses().stream()
                .filter(item -> Objects.equals(mapper.toLong(item.get("userId")), session.userId()))
                .map(this::miniAddress)
                .toList(),
            "serviceTypes", mapper.listServiceTypes().stream()
                .filter(this::active)
                .map(this::miniServiceType)
                .toList()
        );
    }

    @Override
    public Map<String, Object> calcFee(AppSession session, AppOrderCalcFeeRequestDTO body) {
        requireSchoolCampusSelected(session);
        return calcFeeData(currentUser(session), body);
    }

    @Override
    public Map<String, Object> createExpress(AppSession session, AppOrderCreateRequestDTO body) {
        return createOrder(session, "express", body);
    }

    @Override
    public Map<String, Object> createTakeout(AppSession session, AppOrderCreateRequestDTO body) {
        return createOrder(session, "takeout", body);
    }

    @Override
    public Map<String, Object> createBuy(AppSession session, AppOrderCreateRequestDTO body) {
        return createOrder(session, "buy", body);
    }

    @Override
    public Map<String, Object> createDelivery(AppSession session, AppOrderCreateRequestDTO body) {
        return createOrder(session, "delivery", body);
    }

    @Override
    public Map<String, Object> createCustom(AppSession session, AppOrderCreateRequestDTO body) {
        return createOrder(session, "custom", body);
    }

    @Override
    public List<Map<String, Object>> myOrders(AppSession session, String status) {
        return mapper.listOrders().stream()
            .filter(item -> Objects.equals(mapper.toLong(item.get("userId")), session.userId()))
            .filter(item -> !Integer.valueOf(1).equals(mapper.toInt(item.get("deleted"))))
            .filter(item -> "ALL".equalsIgnoreCase(status) || status.equalsIgnoreCase(String.valueOf(item.get("orderStatus"))))
            .sorted((a, b) -> mapper.toLocalDateTime(b.get("createdTime")).compareTo(mapper.toLocalDateTime(a.get("createdTime"))))
            .map(this::miniOrder)
            .toList();
    }

    @Override
    public Map<String, Object> orderDetail(AppSession session, Long orderId) {
        return miniOrderDetail(ownedOrder(orderId, session.userId()));
    }

    @Override
    public List<Map<String, Object>> orderLogs(AppSession session, Long orderId) {
        ownedOrder(orderId, session.userId());
        return mapper.orderLogsByOrderId(orderId).stream().map(this::miniOrderLog).toList();
    }

    @Override
    public Map<String, Object> runnerContact(AppSession session, Long orderId) {
        Map<String, Object> order = ownedOrder(orderId, session.userId());
        return Map.of("runnerName", order.getOrDefault("runnerName", "待接单"), "runnerPhone", order.getOrDefault("runnerPhone", ""));
    }

    @Override
    public void cancelOrder(AppSession session, Long orderId) {
        Map<String, Object> order = ownedOrderForUpdate(orderId, session.userId());
        if (!List.of("WAIT_PAY", "WAIT_ACCEPT", "ACCEPTED").contains(String.valueOf(order.get("orderStatus")))) {
            throw new BizException("当前订单状态不允许取消");
        }
        updateOrderStatus(order, "CANCELED", "user", session.userId(), String.valueOf(currentUser(session).get("nickname")), "用户取消订单", null);
        order.put("cancelTime", LocalDateTime.now());
        order.put("cancelType", "user");
        order.put("cancelReason", "用户主动取消");
        mapper.updateRecord("ord_order", mapper.toLong(order.get("id")), order);
    }

    @Override
    public void confirmOrder(AppSession session, Long orderId) {
        Map<String, Object> order = ownedOrderForUpdate(orderId, session.userId());
        if (!List.of("WAIT_CONFIRM", "IN_PROGRESS").contains(String.valueOf(order.get("orderStatus")))) {
            throw new BizException("当前订单状态不允许确认完成");
        }
        updateOrderStatus(order, "FINISHED", "user", session.userId(), String.valueOf(currentUser(session).get("nickname")), "用户确认完成", null);
        order.put("finishTime", LocalDateTime.now());
        mapper.updateRecord("ord_order", mapper.toLong(order.get("id")), order);
        settleRunnerIncome(order);
        int finishReward = pointLotteryService.intRule("point.order.finish", 10);
        if (finishReward > 0) {
            pointLotteryService.awardPoints(
                session.userId(),
                currentSchoolId(session),
                currentCampusId(session),
                finishReward,
                "ORDER_FINISH",
                String.valueOf(orderId),
                "订单完成奖励积分"
            );
        }
    }

    @Override
    public Map<String, Object> recreateOrder(AppSession session, Long orderId) {
        Map<String, Object> order = ownedOrder(orderId, session.userId());
        return Map.of(
            "bizType", order.get("bizType"),
            "pickupAddress", order.get("pickupAddress"),
            "deliveryAddress", order.get("deliveryAddress"),
            "remark", order.get("remark"),
            "weight", order.get("goodsWeight"),
            "extension", order.get("extension")
        );
    }

    @Override
    public Map<String, Object> payCreate(AppSession session, AppOrderPayCreateRequestDTO body) {
        Map<String, Object> order = ownedOrderForUpdate(body.getOrderId(), session.userId());
        if (mapper.toInt(order.get("payStatus")) == 1) {
            return Map.of("paid", true, "orderId", body.getOrderId());
        }
        order.put("payStatus", 1);
        order.put("updatedTime", LocalDateTime.now());
        mapper.updateRecord("ord_order", body.getOrderId(), order);
        mapper.insertRecord("pay_payment", mapper.record(
            "orderId", body.getOrderId(),
            "orderNo", order.get("orderNo"),
            "payNo", mapper.nextCode("PAY"),
            "payChannel", body.getPayChannel() == null || body.getPayChannel().isBlank() ? "wechat" : body.getPayChannel(),
            "transactionNo", mapper.nextCode("TXN"),
            "payAmount", order.get("payAmount"),
            "payStatus", 1,
            "payTime", LocalDateTime.now(),
            "notifyTime", LocalDateTime.now(),
            "createdTime", LocalDateTime.now(),
            "updatedTime", LocalDateTime.now()
        ));
        markCouponUsed(session.userId(), body.getOrderId(), mapper.toDouble(order.get("discountAmount")));
        updateOrderStatus(order, "WAIT_ACCEPT", "user", session.userId(), String.valueOf(currentUser(session).get("nickname")), "订单支付成功", null);
        int payReward = pointLotteryService.intRule("point.order.pay", 0);
        if (payReward > 0) {
            pointLotteryService.awardPoints(
                session.userId(),
                currentSchoolId(session),
                currentCampusId(session),
                payReward,
                "ORDER_PAY",
                String.valueOf(body.getOrderId()),
                "订单支付奖励积分"
            );
        }
        return Map.of("paid", true, "orderId", body.getOrderId());
    }

    @Override
    public Map<String, Object> payResult(AppSession session, Long orderId) {
        Map<String, Object> order = ownedOrder(orderId, session.userId());
        return Map.of("orderId", orderId, "paid", mapper.toInt(order.get("payStatus")) == 1, "payStatus", order.get("payStatus"), "orderStatus", order.get("orderStatus"));
    }

    @Override
    public void cancelUnpaid(AppSession session, Long orderId) {
        Map<String, Object> order = ownedOrder(orderId, session.userId());
        if (mapper.toInt(order.get("payStatus")) == 1) {
            throw new BizException("订单已支付，不能取消未支付订单");
        }
        cancelOrder(session, orderId);
    }

    @Override
    public void comment(AppSession session, AppOrderCommentRequestDTO body) {
        Map<String, Object> order = ownedOrder(body.getOrderId(), session.userId());
        if (!"FINISHED".equals(String.valueOf(order.get("orderStatus")))) {
            throw new BizException("订单完成后才能评价");
        }
        mapper.insertRecord("afs_comment", mapper.record(
            "orderId", body.getOrderId(),
            "userId", session.userId(),
            "runnerId", order.get("runnerId"),
            "ratingScore", body.getScore(),
            "content", body.getContent(),
            "imgUrls", body.getImgUrls(),
            "isAnonymous", body.isAnonymous() ? 1 : 0,
            "isAppend", 0,
            "status", 1,
            "createdTime", LocalDateTime.now(),
            "updatedTime", LocalDateTime.now()
        ));
    }

    @Override
    public List<Map<String, Object>> myComments(AppSession session) {
        return mapper.listTable("afs_comment").stream()
            .filter(item -> Objects.equals(mapper.toLong(item.get("userId")), session.userId()))
            .map(item -> Map.of(
                "id", item.get("id"),
                "orderId", item.get("orderId"),
                "score", item.get("ratingScore"),
                "content", item.get("content"),
                "createdTime", item.get("createdTime")
            ))
            .toList();
    }

    @Override
    public Map<String, Object> complaint(AppSession session, AppOrderComplaintRequestDTO body) {
        Map<String, Object> order = ownedOrderForUpdate(body.getOrderId(), session.userId());
        Map<String, Object> complaint = mapper.insertRecord("afs_complaint", mapper.record(
            "complaintNo", mapper.nextCode("CP"),
            "orderId", body.getOrderId(),
            "userId", session.userId(),
            "runnerId", order.get("runnerId"),
            "complaintType", body.getType() == null || body.getType().isBlank() ? "其他" : body.getType(),
            "complaintContent", body.getReason(),
            "complaintImg", body.getImgUrls(),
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
        mapper.insertRecord("afs_complaint_log", mapper.record(
            "complaintId", complaint.get("id"),
            "operRole", "user",
            "operUserId", session.userId(),
            "content", body.getReason(),
            "attachment", body.getImgUrls(),
            "createdTime", LocalDateTime.now()
        ));
        updateOrderStatus(order, "AFTER_SALE", "user", session.userId(), String.valueOf(currentUser(session).get("nickname")), "用户发起售后投诉", null);
        return miniComplaint(complaint);
    }

    @Override
    public List<Map<String, Object>> myComplaints(AppSession session) {
        return mapper.listComplaints().stream()
            .filter(item -> Objects.equals(mapper.toLong(item.get("userId")), session.userId()))
            .map(this::miniComplaint)
            .toList();
    }

    @Override
    public Map<String, Object> complaintDetail(AppSession session, Long id) {
        Map<String, Object> complaint = mapper.getById("afs_complaint", id, "售后单");
        if (!Objects.equals(mapper.toLong(complaint.get("userId")), session.userId())) {
            throw new BizException(403, "无权查看该售后单");
        }
        return Map.of(
            "id", complaint.get("id"),
            "complaintNo", complaint.get("complaintNo"),
            "orderId", complaint.get("orderId"),
            "type", complaint.get("complaintType"),
            "reason", complaint.get("complaintContent"),
            "status", complaint.get("status"),
            "resultDesc", complaint.get("resultDesc"),
            "logs", mapper.complaintLogsByComplaintId(id),
            "createdTime", complaint.get("createdTime")
        );
    }

    private Map<String, Object> createOrder(AppSession session, String bizType, AppOrderCreateRequestDTO body) {
        Map<String, Object> user = currentUser(session);
        requireSchoolCampusSelected(session);
        Map<String, Object> serviceType = serviceTypeByBizType(bizType);
        Map<String, Object> fee = calcFeeData(user, new AppOrderCalcFeeRequestDTO(
            bizType,
            body.getWeight(),
            body.isUrgent(),
            body.isNight(),
            body.getCouponAmount(),
            body.getBaseFee(),
            body.getUrgentFee()
        ));
        Map<String, Object> order = mapper.insertRecord("ord_order", mapper.record(
            "orderNo", mapper.nextCode("ORD"),
            "userId", session.userId(),
            "runnerId", null,
            "campusId", user.get("campusId"),
            "serviceTypeId", serviceType.get("id"),
            "bizType", normalizeBizType(bizType),
            "orderStatus", "WAIT_PAY",
            "payStatus", 0,
            "dispatchMode", "grab",
            "pickupBuildingId", null,
            "pickupAddress", body.getPickupAddress(),
            "pickupContactName", "待联系",
            "pickupContactPhone", String.valueOf(user.get("phone")),
            "deliveryBuildingId", null,
            "deliveryAddress", body.getDeliveryAddress(),
            "deliveryContactName", user.get("nickname"),
            "deliveryContactPhone", user.get("phone"),
            "expectTime", LocalDateTime.now().plusHours(1),
            "isUrgent", body.isUrgent() ? 1 : 0,
            "remark", body.getRemark(),
            "goodsCount", 1,
            "goodsWeight", body.getWeight() == null ? 1D : body.getWeight(),
            "goodsAmount", body.getBudgetAmount() == null ? 0D : body.getBudgetAmount(),
            "baseFee", fee.get("baseFee"),
            "extraFee", sumMoney(fee.get("urgentFee"), fee.get("nightFee"), fee.get("weightFee")),
            "discountAmount", fee.get("couponAmount"),
            "payAmount", fee.get("totalAmount"),
            "runnerIncomeAmount", round(mapper.toDouble(fee.get("totalAmount")) * 0.6),
            "platformCommissionAmount", round(mapper.toDouble(fee.get("totalAmount")) * 0.4),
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
        insertOrderExtension(mapper.toLong(order.get("id")), normalizeBizType(bizType), body);
        mapper.insertRecord("ord_order_log", mapper.record(
            "orderId", order.get("id"),
            "fromStatus", null,
            "toStatus", "WAIT_PAY",
            "operRole", "user",
            "operUserId", session.userId(),
            "operUserName", user.get("nickname"),
            "remark", "提交订单，待支付",
            "proofImg", null,
            "createdTime", LocalDateTime.now()
        ));
        return miniOrderDetail(mapper.enrichOrder(mapper.getById("ord_order", mapper.toLong(order.get("id")), "订单")));
    }

    private Map<String, Object> miniOrder(Map<String, Object> raw) {
        Map<String, Object> order = mapper.enrichOrder(raw);
        Map<String, Object> serviceType = mapper.listServiceTypes().stream()
            .filter(item -> Objects.equals(mapper.toLong(item.get("id")), mapper.toLong(order.get("serviceTypeId"))))
            .findFirst()
            .orElse(null);
        Map<String, Object> result = new java.util.LinkedHashMap<>();
        result.put("id", order.get("id"));
        result.put("orderNo", order.get("orderNo"));
        result.put("serviceType", order.get("bizType"));
        result.put("serviceTypeName", serviceType == null ? order.get("bizType") : serviceType.get("serviceName"));
        result.put("title", (serviceType == null ? "校园服务" : serviceType.get("serviceName")) + " 路 " + order.get("pickupAddress"));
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
        Map<String, Object> data = new java.util.LinkedHashMap<>(miniOrder(order));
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
        return Map.of(
            "id", item.get("id"),
            "title", item.get("remark") == null ? item.get("toStatus") : item.get("remark"),
            "time", item.get("createdTime"),
            "toStatus", item.get("toStatus")
        );
    }

    private Map<String, Object> miniAddress(Map<String, Object> item) {
        return Map.of(
            "id", item.get("id"),
            "name", item.get("contactName"),
            "phone", item.get("contactPhone"),
            "campusId", item.get("campusId"),
            "detail", item.get("detailAddress"),
            "isDefault", mapper.toInt(item.get("isDefault")) == 1
        );
    }

    private Map<String, Object> miniServiceType(Map<String, Object> item) {
        String icon = "服";
        return Map.of(
            "id", item.get("id"),
            "key", String.valueOf(item.get("serviceCode")).toLowerCase(java.util.Locale.ROOT),
            "name", item.get("serviceName"),
            "icon", icon,
            "iconText", icon,
            "desc", item.get("description") == null ? "校园即时服务" : item.get("description")
        );
    }

    private Map<String, Object> calcFeeData(Map<String, Object> user, AppOrderCalcFeeRequestDTO body) {
        serviceTypeByBizType(body.getServiceType());
        double baseFee = body.getBaseFee() == null ? 5D : body.getBaseFee();
        double urgentFee = body.isUrgent() ? (body.getUrgentFee() == null ? 2D : body.getUrgentFee()) : 0D;
        double nightFee = body.isNight() ? 2D : 0D;
        double weight = body.getWeight() == null ? 0D : body.getWeight();
        double weightFee = weight > 5D ? 2D : 0D;
        double couponAmount = body.getCouponAmount() == null ? 0D : body.getCouponAmount();
        double total = Math.max(baseFee + urgentFee + nightFee + weightFee - couponAmount, 0D);
        Map<String, Object> data = new java.util.LinkedHashMap<>();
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
        mapper.updateRecord("ord_order", mapper.toLong(order.get("id")), order);
        mapper.insertRecord("ord_order_log", mapper.record(
            "orderId", order.get("id"),
            "fromStatus", fromStatus,
            "toStatus", newStatus,
            "operRole", operRole,
            "operUserId", operUserId,
            "operUserName", operUserName,
            "remark", remark,
            "proofImg", proofImg,
            "createdTime", LocalDateTime.now()
        ));
    }

    private void settleRunnerIncome(Map<String, Object> order) {
        Long runnerId = mapper.toLong(order.get("runnerId"));
        if (runnerId == null) {
            return;
        }
        boolean exists = mapper.listRunnerIncomes().stream()
            .anyMatch(item -> Objects.equals(mapper.toLong(item.get("orderId")), mapper.toLong(order.get("id"))));
        if (exists) {
            return;
        }
        double incomeAmount = mapper.toDouble(order.get("runnerIncomeAmount"));
        Map<String, Object> account = mapper.listRunnerAccounts().stream()
            .filter(item -> Objects.equals(mapper.toLong(item.get("runnerId")), runnerId))
            .findFirst()
            .orElse(null);
        if (account == null) {
            account = mapper.insertRecord("usr_runner_account", mapper.record(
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
        double before = mapper.toDouble(account.get("availableBalance")) + mapper.toDouble(account.get("frozenBalance"));
        double after = before + incomeAmount;
        mapper.insertRecord("usr_runner_income", mapper.record(
            "runnerId", runnerId,
            "orderId", order.get("id"),
            "incomeType", "订单结算",
            "amount", incomeAmount,
            "balanceBefore", before,
            "balanceAfter", after,
            "remark", "订单完成后进入冻结收益，7天后解冻",
            "createdTime", LocalDateTime.now()
        ));
        account.put("frozenBalance", round(mapper.toDouble(account.get("frozenBalance")) + incomeAmount));
        account.put("totalIncome", round(mapper.toDouble(account.get("totalIncome")) + incomeAmount));
        account.put("updatedTime", LocalDateTime.now());
        mapper.updateRecord("usr_runner_account", mapper.toLong(account.get("id")), account);
    }

    private void markCouponUsed(Long userId, Long orderId, double discountAmount) {
        if (discountAmount <= 0) {
            return;
        }
        Map<String, Object> coupon = mapper.listTable("mkt_user_coupon").stream()
            .filter(item -> Objects.equals(mapper.toLong(item.get("userId")), userId))
            .filter(item -> mapper.toInt(item.get("status")) == 0)
            .findFirst()
            .orElse(null);
        if (coupon == null) {
            return;
        }
        coupon.put("status", 1);
        coupon.put("useTime", LocalDateTime.now());
        coupon.put("orderId", orderId);
        coupon.put("updatedTime", LocalDateTime.now());
        mapper.updateRecord("mkt_user_coupon", mapper.toLong(coupon.get("id")), coupon);
    }

    private Map<String, Object> ownedOrder(Long orderId, Long userId) {
        Map<String, Object> order = mapper.enrichOrder(mapper.getById("ord_order", orderId, "订单"));
        if (!Objects.equals(mapper.toLong(order.get("userId")), userId)) {
            throw new BizException(403, "无权访问该订单");
        }
        return order;
    }

    private Map<String, Object> ownedOrderForUpdate(Long orderId, Long userId) {
        Map<String, Object> order = mapper.getById("ord_order", orderId, "订单");
        if (!Objects.equals(mapper.toLong(order.get("userId")), userId)) {
            throw new BizException(403, "无权访问该订单");
        }
        return order;
    }

    private Map<String, Object> currentUser(AppSession session) {
        return mapper.getById("usr_user", session.userId(), "用户");
    }

    private Long currentSchoolId(AppSession session) {
        if (session.schoolId() != null) {
            return session.schoolId();
        }
        Long campusId = currentCampusId(session);
        if (campusId == null) {
            return null;
        }
        return mapper.schoolIdByCampusId(campusId);
    }

    private Long currentCampusId(AppSession session) {
        Map<String, Object> user = currentUser(session);
        return mapper.toLong(user.get("campusId"));
    }

    private void requireSchoolCampusSelected(AppSession session) {
        Long schoolId = currentSchoolId(session);
        Long campusId = currentCampusId(session);
        if (schoolId == null || campusId == null) {
            throw new BizException(409, "请先选择学校和校区");
        }
    }

    private boolean active(Map<String, Object> item) {
        Integer status = mapper.toInt(item.get("status"));
        Integer deleted = mapper.toInt(item.get("deleted"));
        return (status == null || status == 1) && (deleted == null || deleted == 0);
    }

    private void insertOrderExtension(Long orderId, String bizType, AppOrderCreateRequestDTO body) {
        switch (bizType) {
            case "express" -> mapper.insertRecord("ord_order_express", mapper.record("orderId", orderId, "courierCompany", "待确认", "stationName", body.getPickupAddress(), "pickupCode", body.getPickupCode() == null ? "待补充" : body.getPickupCode(), "packageCount", 1, "packageSize", "中件", "isPaidAdvance", 0, "advanceAmount", 0D, "createdTime", LocalDateTime.now(), "updatedTime", LocalDateTime.now()));
            case "takeout" -> mapper.insertRecord("ord_order_takeout", mapper.record("orderId", orderId, "merchantName", body.getGoodsDesc() == null || body.getGoodsDesc().isBlank() ? "校内商家" : body.getGoodsDesc(), "pickupPoint", body.getPickupAddress(), "mealCode", body.getPickupCode(), "estimatedReadyTime", LocalDateTime.now().plusMinutes(20), "isPaid", 1, "createdTime", LocalDateTime.now(), "updatedTime", LocalDateTime.now()));
            case "buy" -> mapper.insertRecord("ord_order_buy", mapper.record("orderId", orderId, "goodsListText", body.getGoodsDesc() == null || body.getGoodsDesc().isBlank() ? "代买商品" : body.getGoodsDesc(), "budgetAmount", body.getBudgetAmount() == null ? 20D : body.getBudgetAmount(), "purchasePlace", body.getPickupAddress(), "allowSubstitute", 1, "receiptImg", null, "createdTime", LocalDateTime.now(), "updatedTime", LocalDateTime.now()));
            case "delivery" -> mapper.insertRecord("ord_order_delivery", mapper.record("orderId", orderId, "goodsName", body.getGoodsDesc() == null || body.getGoodsDesc().isBlank() ? "待送物品" : body.getGoodsDesc(), "goodsType", "日常用品", "isFragile", 0, "estimatedWeight", body.getWeight() == null ? 1D : body.getWeight(), "handoverMode", "当面交接", "createdTime", LocalDateTime.now(), "updatedTime", LocalDateTime.now()));
            case "custom" -> mapper.insertRecord("ord_order_custom", mapper.record("orderId", orderId, "customDesc", body.getGoodsDesc() == null || body.getGoodsDesc().isBlank() ? body.getRemark() : body.getGoodsDesc(), "budgetAmount", body.getBudgetAmount() == null ? 10D : body.getBudgetAmount(), "expectedFinishTime", LocalDateTime.now().plusHours(2), "auditStatus", 1, "rejectReason", null, "createdTime", LocalDateTime.now(), "updatedTime", LocalDateTime.now()));
            default -> throw new BizException("不支持的订单类型");
        }
    }

    private Map<String, Object> miniComplaint(Map<String, Object> item) {
        return Map.of("id", item.get("id"), "complaintNo", item.get("complaintNo"), "orderId", item.get("orderId"), "type", item.get("complaintType"), "reason", item.get("complaintContent"), "status", item.get("status"), "resultDesc", item.get("resultDesc"), "createdTime", item.get("createdTime"));
    }

    private double sumMoney(Object... values) {
        double sum = 0D;
        for (Object value : values) {
            sum += mapper.toDouble(value);
        }
        return round(sum);
    }

    private double round(double value) {
        return java.math.BigDecimal.valueOf(value).setScale(2, java.math.RoundingMode.HALF_UP).doubleValue();
    }

    private Map<String, Object> serviceTypeByBizType(String bizType) {
        String serviceCode = normalizeBizType(bizType).toUpperCase(java.util.Locale.ROOT);
        return mapper.listServiceTypes().stream()
            .filter(this::active)
            .filter(item -> serviceCode.equalsIgnoreCase(String.valueOf(item.get("serviceCode"))))
            .findFirst()
            .orElseThrow(() -> new BizException("服务类型不存在"));
    }

    private String normalizeBizType(String bizType) {
        return bizType == null ? "express" : bizType.trim().toLowerCase(java.util.Locale.ROOT);
    }
}
