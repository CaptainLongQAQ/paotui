package com.yule.admin.service.order.impl;

import com.yule.admin.common.BizException;
import com.yule.admin.common.PageResult;
import com.yule.admin.common.PageUtils;
import com.yule.admin.dto.order.admin.OrderAssignRequestDTO;
import com.yule.admin.dto.order.admin.OrderCancelRequestDTO;
import com.yule.admin.dto.order.admin.OrderExceptionRequestDTO;
import com.yule.admin.mapper.order.OrderAdminMapper;
import com.yule.admin.security.AdminSession;
import com.yule.admin.service.order.OrderAdminService;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class OrderAdminServiceImpl implements OrderAdminService {

    private final OrderAdminMapper mapper;

    public OrderAdminServiceImpl(OrderAdminMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public PageResult<Map<String, Object>> list(AdminSession session,
                                                String orderNo,
                                                String userPhone,
                                                String runnerPhone,
                                                String serviceType,
                                                String orderStatus,
                                                Integer payStatus,
                                                Long schoolId,
                                                int pageNum,
                                                int pageSize) {
        String normalizedServiceType = normalize(serviceType);
        String normalizedOrderStatus = normalize(orderStatus);
        Set<Long> campusScope = resolveCampusScope(session, schoolId);
        List<Map<String, Object>> records = mapper.listOrders().stream()
            .filter(item -> campusScope.contains(mapper.toLong(item.get("campusId"))))
            .map(mapper::enrichOrder)
            .map(this::enrichSchoolCampus)
            .filter(item -> mapper.containsText(item.get("orderNo"), orderNo))
            .filter(item -> mapper.containsText(item.get("userPhone"), userPhone))
            .filter(item -> mapper.containsText(item.get("runnerPhone"), runnerPhone))
            .filter(item -> normalizedServiceType == null
                || Objects.equals(String.valueOf(item.get("bizType")), normalizedServiceType)
                || Objects.equals(String.valueOf(item.get("serviceName")), normalizedServiceType))
            .filter(item -> normalizedOrderStatus == null || Objects.equals(String.valueOf(item.get("orderStatus")), normalizedOrderStatus))
            .filter(item -> payStatus == null || Objects.equals(mapper.toInt(item.get("payStatus")), payStatus))
            .sorted((a, b) -> String.valueOf(b.get("createdTime")).compareTo(String.valueOf(a.get("createdTime"))))
            .collect(Collectors.toList());
        return PageUtils.page(records, pageNum, pageSize);
    }

    @Override
    public Map<String, Object> detail(AdminSession session, Long id) {
        Map<String, Object> order = mapper.getById("ord_order", id, "订单");
        requireCampusScope(session, order.get("campusId"), "无权查看该订单");
        Map<String, Object> result = enrichSchoolCampus(mapper.enrichOrder(order));
        result.put("logs", mapper.orderLogsByOrderId(id));
        result.put("paymentInfo", mapper.listPayments().stream().filter(item -> Objects.equals(mapper.toLong(item.get("orderId")), id)).findFirst().orElse(null));
        result.put("refundInfo", mapper.listRefunds().stream().filter(item -> Objects.equals(mapper.toLong(item.get("orderId")), id)).findFirst().orElse(null));
        result.put("complaintInfo", mapper.listComplaints().stream().filter(item -> Objects.equals(mapper.toLong(item.get("orderId")), id)).findFirst().orElse(null));
        return result;
    }

    @Override
    public void assign(AdminSession session, Long id, OrderAssignRequestDTO body, String requestUri) {
        Map<String, Object> order = mapper.getById("ord_order", id, "订单");
        requireCampusScope(session, order.get("campusId"), "无权操作该订单");
        if (body == null || body.getRunnerId() == null) {
            throw new BizException(400, "runnerId不能为空");
        }
        Map<String, Object> runner = mapper.getById("usr_runner_profile", body.getRunnerId(), "跑腿员");
        if (!Objects.equals(mapper.toLong(runner.get("campusId")), mapper.toLong(order.get("campusId")))) {
            throw new BizException(400, "只能派单给同校区跑腿员");
        }

        order.put("runnerId", body.getRunnerId());
        order.put("dispatchMode", "assign");
        order.put("orderStatus", "ACCEPTED");
        order.put("acceptTime", LocalDateTime.now());
        order.put("updatedTime", LocalDateTime.now());
        mapper.updateRecord("ord_order", id, order);
        mapper.insertRecord("ord_order_assign", mapper.record("orderId", id, "assignType", "人工派单", "runnerId", body.getRunnerId(), "assignAdminId", session.adminId(), "assignStatus", 1, "remark", body.getRemark(), "createdTime", LocalDateTime.now()));
        mapper.insertRecord("ord_order_log", mapper.record("orderId", id, "fromStatus", "WAIT_ACCEPT", "toStatus", "ACCEPTED", "operRole", "admin", "operUserId", session.adminId(), "operUserName", session.nickname(), "remark", body.getRemark() == null ? "后台人工派单" : body.getRemark(), "createdTime", LocalDateTime.now()));
        mapper.addOperLog(session.adminId(), "订单管理", "ORDER_ASSIGN", requestUri, body.getRunnerId());
    }

    @Override
    public void cancel(AdminSession session, Long id, OrderCancelRequestDTO body, String requestUri) {
        Map<String, Object> order = mapper.getById("ord_order", id, "订单");
        requireCampusScope(session, order.get("campusId"), "无权操作该订单");
        String fromStatus = String.valueOf(order.get("orderStatus"));
        order.put("orderStatus", "CANCELED");
        order.put("cancelType", "平台取消");
        order.put("cancelReason", body == null ? null : body.getCancelReason());
        order.put("cancelTime", LocalDateTime.now());
        order.put("updatedTime", LocalDateTime.now());
        mapper.updateRecord("ord_order", id, order);
        mapper.insertRecord("ord_order_log", mapper.record("orderId", id, "fromStatus", fromStatus, "toStatus", "CANCELED", "operRole", "admin", "operUserId", session.adminId(), "operUserName", session.nickname(), "remark", body == null ? null : body.getCancelReason(), "createdTime", LocalDateTime.now()));
        mapper.addOperLog(session.adminId(), "订单管理", "ORDER_CANCEL", requestUri, body == null ? null : body.getCancelReason());
    }

    @Override
    public void markException(AdminSession session, Long id, OrderExceptionRequestDTO body, String requestUri) {
        Map<String, Object> order = mapper.getById("ord_order", id, "订单");
        requireCampusScope(session, order.get("campusId"), "无权操作该订单");
        String remark = body == null ? null : body.getRemark();
        order.put("remark", remark);
        order.put("updatedTime", LocalDateTime.now());
        mapper.updateRecord("ord_order", id, order);
        mapper.insertRecord("ord_order_log", mapper.record("orderId", id, "fromStatus", order.get("orderStatus"), "toStatus", order.get("orderStatus"), "operRole", "admin", "operUserId", session.adminId(), "operUserName", session.nickname(), "remark", "异常标记：" + remark, "createdTime", LocalDateTime.now()));
        mapper.addOperLog(session.adminId(), "订单管理", "ORDER_EXCEPTION", requestUri, remark);
    }

    @Override
    public List<Map<String, Object>> logs(AdminSession session, Long id) {
        Map<String, Object> order = mapper.getById("ord_order", id, "订单");
        requireCampusScope(session, order.get("campusId"), "无权查看该订单日志");
        return mapper.orderLogsByOrderId(id);
    }

    @Override
    public List<Map<String, Object>> export(AdminSession session, String orderStatus, Integer payStatus, Long schoolId) {
        String normalizedOrderStatus = normalize(orderStatus);
        Set<Long> campusScope = resolveCampusScope(session, schoolId);
        return mapper.listOrders().stream()
            .filter(item -> campusScope.contains(mapper.toLong(item.get("campusId"))))
            .map(mapper::enrichOrder)
            .map(this::enrichSchoolCampus)
            .filter(item -> normalizedOrderStatus == null || Objects.equals(String.valueOf(item.get("orderStatus")), normalizedOrderStatus))
            .filter(item -> payStatus == null || Objects.equals(mapper.toInt(item.get("payStatus")), payStatus))
            .toList();
    }

    private Set<Long> resolveCampusScope(AdminSession session, Long schoolId) {
        if (session.superAdmin()) {
            if (schoolId == null) {
                return mapper.listCampuses().stream()
                    .map(item -> mapper.toLong(item.get("id")))
                    .filter(Objects::nonNull)
                    .collect(Collectors.toCollection(LinkedHashSet::new));
            }
            Map<String, Object> school = mapper.schoolById(schoolId);
            if (school == null) {
                throw new BizException(400, "学校不存在");
            }
            return mapper.campusIdsBySchoolId(schoolId).stream().collect(Collectors.toCollection(LinkedHashSet::new));
        }
        Long currentSchoolId = session.schoolId();
        if (currentSchoolId == null) {
            return Set.of();
        }
        return mapper.campusIdsBySchoolId(currentSchoolId).stream().collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private void requireCampusScope(AdminSession session, Object campusIdValue, String message) {
        Long campusId = mapper.toLong(campusIdValue);
        if (campusId == null) {
            if (session.superAdmin()) {
                return;
            }
            throw new BizException(403, message);
        }
        if (session.superAdmin()) {
            return;
        }
        Long schoolId = session.schoolId();
        if (schoolId == null) {
            throw new BizException(403, message);
        }
        if (!mapper.campusIdsBySchoolId(schoolId).contains(campusId)) {
            throw new BizException(403, message);
        }
    }

    private Map<String, Object> enrichSchoolCampus(Map<String, Object> source) {
        Map<String, Object> data = mapper.cloneRecord(source);
        Long campusId = mapper.toLong(data.get("campusId"));
        if (campusId == null) {
            return data;
        }
        Map<String, Object> campus = mapper.listCampuses().stream()
            .filter(item -> Objects.equals(mapper.toLong(item.get("id")), campusId))
            .findFirst()
            .orElse(null);
        if (campus == null) {
            return data;
        }
        data.put("campusName", campus.get("campusName"));
        Long schoolId = mapper.toLong(campus.get("schoolId"));
        data.put("schoolId", schoolId);
        Map<String, Object> school = mapper.schoolById(schoolId);
        if (school != null) {
            data.put("schoolName", school.get("schoolName"));
            data.put("schoolCode", school.get("schoolCode"));
        }
        return data;
    }

    private String normalize(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}

