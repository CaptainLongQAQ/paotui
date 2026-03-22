package com.yule.admin.service.finance.impl;

import com.yule.admin.common.BizException;
import com.yule.admin.common.PageResult;
import com.yule.admin.common.PageUtils;
import com.yule.admin.dto.finance.admin.FinanceApplyRefundRequestDTO;
import com.yule.admin.dto.finance.admin.FinanceRejectWithdrawRequestDTO;
import com.yule.admin.mapper.common.LegacyStoreMapper;
import com.yule.admin.security.AdminSession;
import com.yule.admin.service.finance.FinanceAdminService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class FinanceAdminServiceImpl implements FinanceAdminService {

    private final LegacyStoreMapper mapper;

    public FinanceAdminServiceImpl(LegacyStoreMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public PageResult<Map<String, Object>> payments(AdminSession session, String keyword, Integer status, Long schoolId, int pageNum, int pageSize) {
        Set<Long> campusScope = resolveCampusScope(session, schoolId);
        List<Map<String, Object>> records = mapper.listPayments().stream()
            .filter(item -> paymentInScope(item, campusScope))
            .filter(item -> mapper.containsText(item.get("orderNo"), keyword) || mapper.containsText(item.get("payNo"), keyword) || mapper.containsText(item.get("transactionNo"), keyword))
            .filter(item -> status == null || Objects.equals(mapper.toInt(item.get("payStatus")), status))
            .sorted((a, b) -> String.valueOf(b.get("createdTime")).compareTo(String.valueOf(a.get("createdTime"))))
            .collect(Collectors.toList());
        return PageUtils.page(records, pageNum, pageSize);
    }

    @Override
    public PageResult<Map<String, Object>> refunds(AdminSession session, String keyword, Integer status, Long schoolId, int pageNum, int pageSize) {
        Set<Long> campusScope = resolveCampusScope(session, schoolId);
        List<Map<String, Object>> records = mapper.listRefunds().stream()
            .filter(item -> refundInScope(item, campusScope))
            .filter(item -> mapper.containsText(item.get("refundNo"), keyword) || mapper.containsText(item.get("refundReason"), keyword))
            .filter(item -> status == null || Objects.equals(mapper.toInt(item.get("refundStatus")), status))
            .sorted((a, b) -> String.valueOf(b.get("createdTime")).compareTo(String.valueOf(a.get("createdTime"))))
            .collect(Collectors.toList());
        return PageUtils.page(records, pageNum, pageSize);
    }

    @Override
    public void applyRefund(AdminSession session, FinanceApplyRefundRequestDTO body, String requestUri) {
        Map<String, Object> payment = mapper.getById("pay_payment", body.getPaymentId(), "支付记录");
        Map<String, Object> order = orderById(mapper.toLong(payment.get("orderId")));
        requireCampusScope(session, order.get("campusId"), "无权操作该支付订单");
        mapper.insertRecord("pay_refund", mapper.record(
            "orderId", payment.get("orderId"),
            "refundNo", mapper.nextCode("RF"),
            "paymentId", body.getPaymentId(),
            "refundAmount", body.getRefundAmount(),
            "refundReason", body.getRefundReason(),
            "refundStatus", 1,
            "refundChannel", "wechat",
            "transactionRefundNo", mapper.nextCode("WXRF"),
            "applyUserRole", "admin",
            "auditAdminId", session.adminId(),
            "refundTime", LocalDateTime.now(),
            "createdTime", LocalDateTime.now(),
            "updatedTime", LocalDateTime.now()
        ));
        mapper.addOperLog(session.adminId(), "财务结算", "APPLY_REFUND", requestUri, body.getRefundReason());
    }

    @Override
    public PageResult<Map<String, Object>> runnerIncomes(AdminSession session, String keyword, Long schoolId, int pageNum, int pageSize) {
        Set<Long> campusScope = resolveCampusScope(session, schoolId);
        List<Map<String, Object>> records = mapper.listRunnerIncomes().stream()
            .map(item -> {
                Map<String, Object> result = mapper.cloneRecord(item);
                Map<String, Object> runner = mapper.listRunners().stream().filter(r -> Objects.equals(mapper.toLong(r.get("id")), mapper.toLong(item.get("runnerId")))).findFirst().orElse(null);
                result.put("runnerNo", runner == null ? null : runner.get("runnerNo"));
                result.put("campusId", runner == null ? null : runner.get("campusId"));
                return result;
            })
            .filter(item -> campusScope.contains(mapper.toLong(item.get("campusId"))))
            .filter(item -> mapper.containsText(item.get("runnerNo"), keyword) || mapper.containsText(item.get("incomeType"), keyword))
            .sorted((a, b) -> String.valueOf(b.get("createdTime")).compareTo(String.valueOf(a.get("createdTime"))))
            .map(this::enrichSchoolCampus)
            .collect(Collectors.toList());
        return PageUtils.page(records, pageNum, pageSize);
    }

    @Override
    public PageResult<Map<String, Object>> withdraws(AdminSession session, Integer status, String keyword, Long schoolId, int pageNum, int pageSize) {
        Set<Long> campusScope = resolveCampusScope(session, schoolId);
        List<Map<String, Object>> records = mapper.listWithdraws().stream()
            .map(item -> {
                Map<String, Object> result = mapper.cloneRecord(item);
                Map<String, Object> runner = mapper.listRunners().stream().filter(r -> Objects.equals(mapper.toLong(r.get("id")), mapper.toLong(item.get("runnerId")))).findFirst().orElse(null);
                result.put("runnerNo", runner == null ? null : runner.get("runnerNo"));
                result.put("campusId", runner == null ? null : runner.get("campusId"));
                return result;
            })
            .filter(item -> campusScope.contains(mapper.toLong(item.get("campusId"))))
            .filter(item -> status == null || Objects.equals(mapper.toInt(item.get("status")), status))
            .filter(item -> mapper.containsText(item.get("withdrawNo"), keyword) || mapper.containsText(item.get("runnerNo"), keyword))
            .sorted((a, b) -> String.valueOf(b.get("createdTime")).compareTo(String.valueOf(a.get("createdTime"))))
            .map(this::enrichSchoolCampus)
            .collect(Collectors.toList());
        return PageUtils.page(records, pageNum, pageSize);
    }

    @Override
    public void approveWithdraw(AdminSession session, Long id, String requestUri) {
        Map<String, Object> withdraw = mapper.getById("usr_runner_withdraw", id, "提现申请");
        Map<String, Object> runner = mapper.listRunners().stream()
            .filter(item -> Objects.equals(mapper.toLong(item.get("id")), mapper.toLong(withdraw.get("runnerId"))))
            .findFirst()
            .orElseThrow(() -> new BizException("跑腿员不存在"));
        requireCampusScope(session, runner.get("campusId"), "无权审核该提现申请");

        if (!Objects.equals(mapper.toInt(withdraw.get("status")), 3)) {
            withdraw.put("status", 3);
            withdraw.put("auditAdminId", session.adminId());
            withdraw.put("auditTime", LocalDateTime.now());
            withdraw.put("transferTime", LocalDateTime.now());
            withdraw.put("updatedTime", LocalDateTime.now());
            mapper.updateRecord("usr_runner_withdraw", id, withdraw);

            Map<String, Object> account = mapper.listRunnerAccounts().stream()
                .filter(item -> Objects.equals(mapper.toLong(item.get("runnerId")), mapper.toLong(withdraw.get("runnerId"))))
                .findFirst()
                .orElse(null);
            if (account != null) {
                double amount = mapper.toDouble(withdraw.get("realAmount")) > 0 ? mapper.toDouble(withdraw.get("realAmount")) : mapper.toDouble(withdraw.get("amount"));
                account.put("totalWithdraw", mapper.toDouble(account.get("totalWithdraw")) + amount);
                account.put("updatedTime", LocalDateTime.now());
                mapper.updateRecord("usr_runner_account", mapper.toLong(account.get("id")), account);
            }
        }
        mapper.addOperLog(session.adminId(), "财务结算", "APPROVE_WITHDRAW", requestUri, id);
    }

    @Override
    public void rejectWithdraw(AdminSession session, Long id, FinanceRejectWithdrawRequestDTO body, String requestUri) {
        Map<String, Object> withdraw = mapper.getById("usr_runner_withdraw", id, "提现申请");
        Map<String, Object> runner = mapper.listRunners().stream()
            .filter(item -> Objects.equals(mapper.toLong(item.get("id")), mapper.toLong(withdraw.get("runnerId"))))
            .findFirst()
            .orElseThrow(() -> new BizException("跑腿员不存在"));
        requireCampusScope(session, runner.get("campusId"), "无权审核该提现申请");
        withdraw.put("status", 2);
        withdraw.put("rejectReason", body == null ? null : body.getRejectReason());
        withdraw.put("auditAdminId", session.adminId());
        withdraw.put("auditTime", LocalDateTime.now());
        withdraw.put("updatedTime", LocalDateTime.now());
        mapper.updateRecord("usr_runner_withdraw", id, withdraw);
        mapper.addOperLog(session.adminId(), "财务结算", "REJECT_WITHDRAW", requestUri, body == null ? null : body.getRejectReason());
    }

    private Map<String, Object> orderById(Long orderId) {
        return mapper.listOrders().stream()
            .filter(item -> Objects.equals(mapper.toLong(item.get("id")), orderId))
            .findFirst()
            .orElseThrow(() -> new BizException("订单不存在"));
    }

    private boolean paymentInScope(Map<String, Object> payment, Set<Long> campusScope) {
        Long orderId = mapper.toLong(payment.get("orderId"));
        Map<String, Object> order = mapper.listOrders().stream()
            .filter(item -> Objects.equals(mapper.toLong(item.get("id")), orderId))
            .findFirst()
            .orElse(null);
        if (order == null) {
            return false;
        }
        return campusScope.contains(mapper.toLong(order.get("campusId")));
    }

    private boolean refundInScope(Map<String, Object> refund, Set<Long> campusScope) {
        Long orderId = mapper.toLong(refund.get("orderId"));
        Map<String, Object> order = mapper.listOrders().stream()
            .filter(item -> Objects.equals(mapper.toLong(item.get("id")), orderId))
            .findFirst()
            .orElse(null);
        if (order == null) {
            return false;
        }
        return campusScope.contains(mapper.toLong(order.get("campusId")));
    }

    private Set<Long> resolveCampusScope(AdminSession session, Long schoolId) {
        if (session.superAdmin()) {
            if (schoolId == null) {
                return mapper.listCampuses().stream().map(item -> mapper.toLong(item.get("id"))).collect(Collectors.toSet());
            }
            if (mapper.schoolById(schoolId) == null) {
                throw new BizException(400, "学校不存在");
            }
            return mapper.campusIdsBySchoolId(schoolId).stream().collect(Collectors.toSet());
        }
        if (session.schoolId() == null) {
            return Set.of();
        }
        return mapper.campusIdsBySchoolId(session.schoolId()).stream().collect(Collectors.toSet());
    }

    private void requireCampusScope(AdminSession session, Object campusIdValue, String message) {
        Long campusId = mapper.toLong(campusIdValue);
        if (session.superAdmin()) {
            return;
        }
        if (campusId == null || session.schoolId() == null || !mapper.campusBelongsSchool(campusId, session.schoolId())) {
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
}

