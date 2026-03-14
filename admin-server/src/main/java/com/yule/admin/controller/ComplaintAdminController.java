package com.yule.admin.controller;

import com.yule.admin.common.ApiResponse;
import com.yule.admin.common.BizException;
import com.yule.admin.common.PageResult;
import com.yule.admin.common.PageUtils;
import com.yule.admin.store.InMemoryDataStore;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/complaints")
public class ComplaintAdminController extends BaseAdminController {

    private final InMemoryDataStore store;

    public ComplaintAdminController(InMemoryDataStore store) {
        this.store = store;
    }

    @GetMapping
    public ApiResponse<PageResult<Map<String, Object>>> list(HttpServletRequest request,
                                                             @RequestParam(required = false) Integer status,
                                                             @RequestParam(required = false) String keyword,
                                                             @RequestParam(required = false) Long schoolId,
                                                             @RequestParam(defaultValue = "1") int pageNum,
                                                             @RequestParam(defaultValue = "10") int pageSize) {
        Set<Long> campusScope = resolveCampusScope(request, store, schoolId);
        List<Map<String, Object>> records = store.listComplaints().stream()
            .filter(item -> complaintInScope(item, campusScope))
            .filter(item -> status == null || Objects.equals(store.toInt(item.get("status")), status))
            .filter(item -> store.containsText(item.get("complaintNo"), keyword)
                || store.containsText(item.get("complaintType"), keyword)
                || store.containsText(item.get("complaintContent"), keyword))
            .sorted((a, b) -> String.valueOf(b.get("createdTime")).compareTo(String.valueOf(a.get("createdTime"))))
            .collect(Collectors.toList());
        return ApiResponse.success(PageUtils.page(records, pageNum, pageSize));
    }

    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> detail(HttpServletRequest request, @PathVariable Long id) {
        Map<String, Object> complaint = store.getById("afs_complaint", id, "售后单");
        requireComplaintScope(request, complaint);
        Map<String, Object> result = store.cloneRecord(complaint);
        result.put("orderInfo", store.listOrders().stream().filter(item -> Objects.equals(store.toLong(item.get("id")), store.toLong(complaint.get("orderId")))).map(store::enrichOrder).findFirst().orElse(null));
        result.put("logs", store.complaintLogsByComplaintId(id));
        return ApiResponse.success(result);
    }

    @PostMapping("/{id}/handle")
    public ApiResponse<Void> handle(@PathVariable Long id, @RequestBody HandleComplaintRequest body, HttpServletRequest request) {
        Map<String, Object> complaint = store.getById("afs_complaint", id, "售后单");
        requireComplaintScope(request, complaint);
        complaint.put("status", body.status());
        complaint.put("responsibilityType", body.responsibilityType());
        complaint.put("resultDesc", body.resultDesc());
        complaint.put("compensationAmount", body.compensationAmount());
        complaint.put("refundAmount", body.refundAmount());
        complaint.put("handlerAdminId", currentAdminId(request));
        complaint.put("handleTime", LocalDateTime.now());
        complaint.put("updatedTime", LocalDateTime.now());
        store.updateRecord("afs_complaint", id, complaint);
        store.insertRecord("afs_complaint_log", store.record("complaintId", id, "operRole", "admin", "operUserId", currentAdminId(request), "content", body.resultDesc(), "attachment", null, "createdTime", LocalDateTime.now()));
        if (body.refundAmount() != null && body.refundAmount() > 0) {
            Map<String, Object> payment = store.listPayments().stream().filter(item -> Objects.equals(store.toLong(item.get("orderId")), store.toLong(complaint.get("orderId")))).findFirst().orElse(null);
            store.insertRecord("pay_refund", store.record(
                "orderId", complaint.get("orderId"),
                "refundNo", store.nextCode("RF"),
                "paymentId", payment == null ? null : payment.get("id"),
                "refundAmount", body.refundAmount(),
                "refundReason", body.resultDesc(),
                "refundStatus", 1,
                "refundChannel", "wechat",
                "transactionRefundNo", store.nextCode("WXRF"),
                "applyUserRole", "admin",
                "auditAdminId", currentAdminId(request),
                "refundTime", LocalDateTime.now(),
                "createdTime", LocalDateTime.now(),
                "updatedTime", LocalDateTime.now()
            ));
        }
        store.addOperLog(currentAdminId(request), "售后管理", "HANDLE_COMPLAINT", request.getRequestURI(), body.resultDesc(), true, null);
        return ApiResponse.success(null);
    }

    @PostMapping("/{id}/logs")
    public ApiResponse<Void> addLog(@PathVariable Long id, @RequestBody ComplaintLogRequest body, HttpServletRequest request) {
        Map<String, Object> complaint = store.getById("afs_complaint", id, "售后单");
        requireComplaintScope(request, complaint);
        store.insertRecord("afs_complaint_log", store.record("complaintId", id, "operRole", "admin", "operUserId", currentAdminId(request), "content", body.content(), "attachment", body.attachment(), "createdTime", LocalDateTime.now()));
        store.addOperLog(currentAdminId(request), "售后管理", "ADD_COMPLAINT_LOG", request.getRequestURI(), body.content(), true, null);
        return ApiResponse.success(null);
    }

    private boolean complaintInScope(Map<String, Object> complaint, Set<Long> campusScope) {
        Map<String, Object> order = store.listOrders().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("id")), store.toLong(complaint.get("orderId"))))
            .findFirst()
            .orElse(null);
        if (order == null) {
            return false;
        }
        return campusScope.contains(store.toLong(order.get("campusId")));
    }

    private void requireComplaintScope(HttpServletRequest request, Map<String, Object> complaint) {
        Map<String, Object> order = store.listOrders().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("id")), store.toLong(complaint.get("orderId"))))
            .findFirst()
            .orElseThrow(() -> new BizException("关联订单不存在"));
        requireCampusScope(request, store, order.get("campusId"), "无权操作该售后单");
    }

    public record HandleComplaintRequest(Integer status, String responsibilityType, String resultDesc, Double compensationAmount, Double refundAmount) {
    }

    public record ComplaintLogRequest(String content, String attachment) {
    }
}
