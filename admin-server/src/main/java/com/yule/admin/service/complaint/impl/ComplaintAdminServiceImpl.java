package com.yule.admin.service.complaint.impl;

import com.yule.admin.common.BizException;
import com.yule.admin.common.PageResult;
import com.yule.admin.common.PageUtils;
import com.yule.admin.dto.complaint.admin.ComplaintHandleRequestDTO;
import com.yule.admin.dto.complaint.admin.ComplaintLogRequestDTO;
import com.yule.admin.mapper.common.LegacyStoreMapper;
import com.yule.admin.security.AdminSession;
import com.yule.admin.service.complaint.ComplaintAdminService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class ComplaintAdminServiceImpl implements ComplaintAdminService {

    private final LegacyStoreMapper mapper;

    public ComplaintAdminServiceImpl(LegacyStoreMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public PageResult<Map<String, Object>> list(AdminSession session, Integer status, String keyword, Long schoolId, int pageNum, int pageSize) {
        Set<Long> campusScope = resolveCampusScope(session, schoolId);
        List<Map<String, Object>> records = mapper.listComplaints().stream()
            .filter(item -> complaintInScope(item, campusScope))
            .filter(item -> status == null || Objects.equals(mapper.toInt(item.get("status")), status))
            .filter(item -> mapper.containsText(item.get("complaintNo"), keyword)
                || mapper.containsText(item.get("complaintType"), keyword)
                || mapper.containsText(item.get("complaintContent"), keyword))
            .sorted((a, b) -> String.valueOf(b.get("createdTime")).compareTo(String.valueOf(a.get("createdTime"))))
            .collect(Collectors.toList());
        return PageUtils.page(records, pageNum, pageSize);
    }

    @Override
    public Map<String, Object> detail(AdminSession session, Long id) {
        Map<String, Object> complaint = mapper.getById("afs_complaint", id, "售后单");
        requireComplaintScope(session, complaint);
        Map<String, Object> result = mapper.cloneRecord(complaint);
        result.put("orderInfo", mapper.listOrders().stream().filter(item -> Objects.equals(mapper.toLong(item.get("id")), mapper.toLong(complaint.get("orderId")))).map(mapper::enrichOrder).findFirst().orElse(null));
        result.put("logs", mapper.complaintLogsByComplaintId(id));
        return result;
    }

    @Override
    public void handle(AdminSession session, Long id, ComplaintHandleRequestDTO body, String requestUri) {
        Map<String, Object> complaint = mapper.getById("afs_complaint", id, "售后单");
        requireComplaintScope(session, complaint);
        complaint.put("status", body.getStatus());
        complaint.put("responsibilityType", body.getResponsibilityType());
        complaint.put("resultDesc", body.getResultDesc());
        complaint.put("compensationAmount", body.getCompensationAmount());
        complaint.put("refundAmount", body.getRefundAmount());
        complaint.put("handlerAdminId", session.adminId());
        complaint.put("handleTime", LocalDateTime.now());
        complaint.put("updatedTime", LocalDateTime.now());
        mapper.updateRecord("afs_complaint", id, complaint);
        mapper.insertRecord("afs_complaint_log", mapper.record("complaintId", id, "operRole", "admin", "operUserId", session.adminId(), "content", body.getResultDesc(), "attachment", null, "createdTime", LocalDateTime.now()));
        if (body.getRefundAmount() != null && body.getRefundAmount() > 0) {
            Map<String, Object> payment = mapper.listPayments().stream().filter(item -> Objects.equals(mapper.toLong(item.get("orderId")), mapper.toLong(complaint.get("orderId")))).findFirst().orElse(null);
            mapper.insertRecord("pay_refund", mapper.record(
                "orderId", complaint.get("orderId"),
                "refundNo", mapper.nextCode("RF"),
                "paymentId", payment == null ? null : payment.get("id"),
                "refundAmount", body.getRefundAmount(),
                "refundReason", body.getResultDesc(),
                "refundStatus", 1,
                "refundChannel", "wechat",
                "transactionRefundNo", mapper.nextCode("WXRF"),
                "applyUserRole", "admin",
                "auditAdminId", session.adminId(),
                "refundTime", LocalDateTime.now(),
                "createdTime", LocalDateTime.now(),
                "updatedTime", LocalDateTime.now()
            ));
        }
        mapper.addOperLog(session.adminId(), "售后管理", "HANDLE_COMPLAINT", requestUri, body.getResultDesc());
    }

    @Override
    public void addLog(AdminSession session, Long id, ComplaintLogRequestDTO body, String requestUri) {
        Map<String, Object> complaint = mapper.getById("afs_complaint", id, "售后单");
        requireComplaintScope(session, complaint);
        mapper.insertRecord("afs_complaint_log", mapper.record("complaintId", id, "operRole", "admin", "operUserId", session.adminId(), "content", body.getContent(), "attachment", body.getAttachment(), "createdTime", LocalDateTime.now()));
        mapper.addOperLog(session.adminId(), "售后管理", "ADD_COMPLAINT_LOG", requestUri, body.getContent());
    }

    private boolean complaintInScope(Map<String, Object> complaint, Set<Long> campusScope) {
        Map<String, Object> order = mapper.listOrders().stream()
            .filter(item -> Objects.equals(mapper.toLong(item.get("id")), mapper.toLong(complaint.get("orderId"))))
            .findFirst()
            .orElse(null);
        if (order == null) {
            return false;
        }
        return campusScope.contains(mapper.toLong(order.get("campusId")));
    }

    private void requireComplaintScope(AdminSession session, Map<String, Object> complaint) {
        Map<String, Object> order = mapper.listOrders().stream()
            .filter(item -> Objects.equals(mapper.toLong(item.get("id")), mapper.toLong(complaint.get("orderId"))))
            .findFirst()
            .orElseThrow(() -> new BizException("关联订单不存在"));
        requireCampusScope(session, order.get("campusId"), "无权操作该售后单");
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
}

