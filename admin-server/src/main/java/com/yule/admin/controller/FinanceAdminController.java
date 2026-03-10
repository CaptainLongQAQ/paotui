package com.yule.admin.controller;

import com.yule.admin.common.ApiResponse;
import com.yule.admin.common.PageResult;
import com.yule.admin.common.PageUtils;
import com.yule.admin.store.InMemoryDataStore;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class FinanceAdminController extends BaseAdminController {

    private final InMemoryDataStore store;

    public FinanceAdminController(InMemoryDataStore store) {
        this.store = store;
    }

    @GetMapping("/api/admin/payments")
    public ApiResponse<PageResult<Map<String, Object>>> payments(@RequestParam(required = false) String keyword,
                                                                 @RequestParam(required = false) Integer status,
                                                                 @RequestParam(defaultValue = "1") int pageNum,
                                                                 @RequestParam(defaultValue = "10") int pageSize) {
        List<Map<String, Object>> records = store.listPayments().stream()
            .filter(item -> store.containsText(item.get("orderNo"), keyword) || store.containsText(item.get("payNo"), keyword) || store.containsText(item.get("transactionNo"), keyword))
            .filter(item -> status == null || Objects.equals(store.toInt(item.get("payStatus")), status))
            .sorted((a, b) -> String.valueOf(b.get("createdTime")).compareTo(String.valueOf(a.get("createdTime"))))
            .collect(Collectors.toList());
        return ApiResponse.success(PageUtils.page(records, pageNum, pageSize));
    }

    @GetMapping("/api/admin/refunds")
    public ApiResponse<PageResult<Map<String, Object>>> refunds(@RequestParam(required = false) String keyword,
                                                                @RequestParam(required = false) Integer status,
                                                                @RequestParam(defaultValue = "1") int pageNum,
                                                                @RequestParam(defaultValue = "10") int pageSize) {
        List<Map<String, Object>> records = store.listRefunds().stream()
            .filter(item -> store.containsText(item.get("refundNo"), keyword) || store.containsText(item.get("refundReason"), keyword))
            .filter(item -> status == null || Objects.equals(store.toInt(item.get("refundStatus")), status))
            .sorted((a, b) -> String.valueOf(b.get("createdTime")).compareTo(String.valueOf(a.get("createdTime"))))
            .collect(Collectors.toList());
        return ApiResponse.success(PageUtils.page(records, pageNum, pageSize));
    }

    @PostMapping("/api/admin/refunds/apply")
    public ApiResponse<Void> applyRefund(@RequestBody ApplyRefundRequest body, HttpServletRequest request) {
        Map<String, Object> payment = store.getById("pay_payment", body.paymentId(), "支付记录");
        store.insertRecord("pay_refund", store.record(
            "orderId", payment.get("orderId"),
            "refundNo", store.nextCode("RF"),
            "paymentId", body.paymentId(),
            "refundAmount", body.refundAmount(),
            "refundReason", body.refundReason(),
            "refundStatus", 1,
            "refundChannel", "wechat",
            "transactionRefundNo", store.nextCode("WXRF"),
            "applyUserRole", "admin",
            "auditAdminId", currentAdminId(request),
            "refundTime", LocalDateTime.now(),
            "createdTime", LocalDateTime.now(),
            "updatedTime", LocalDateTime.now()
        ));
        store.addOperLog(currentAdminId(request), "财务结算", "APPLY_REFUND", request.getRequestURI(), body.refundReason(), true, null);
        return ApiResponse.success(null);
    }

    @GetMapping("/api/admin/runner-incomes")
    public ApiResponse<PageResult<Map<String, Object>>> runnerIncomes(@RequestParam(required = false) String keyword,
                                                                      @RequestParam(defaultValue = "1") int pageNum,
                                                                      @RequestParam(defaultValue = "10") int pageSize) {
        List<Map<String, Object>> records = store.listRunnerIncomes().stream()
            .map(item -> {
                Map<String, Object> result = store.cloneRecord(item);
                Map<String, Object> runner = store.listRunners().stream().filter(r -> Objects.equals(store.toLong(r.get("id")), store.toLong(item.get("runnerId")))).findFirst().orElse(null);
                result.put("runnerNo", runner == null ? null : runner.get("runnerNo"));
                return result;
            })
            .filter(item -> store.containsText(item.get("runnerNo"), keyword) || store.containsText(item.get("incomeType"), keyword))
            .sorted((a, b) -> String.valueOf(b.get("createdTime")).compareTo(String.valueOf(a.get("createdTime"))))
            .collect(Collectors.toList());
        return ApiResponse.success(PageUtils.page(records, pageNum, pageSize));
    }

    @GetMapping("/api/admin/withdraws")
    public ApiResponse<PageResult<Map<String, Object>>> withdraws(@RequestParam(required = false) Integer status,
                                                                  @RequestParam(required = false) String keyword,
                                                                  @RequestParam(defaultValue = "1") int pageNum,
                                                                  @RequestParam(defaultValue = "10") int pageSize) {
        List<Map<String, Object>> records = store.listWithdraws().stream()
            .map(item -> {
                Map<String, Object> result = store.cloneRecord(item);
                Map<String, Object> runner = store.listRunners().stream().filter(r -> Objects.equals(store.toLong(r.get("id")), store.toLong(item.get("runnerId")))).findFirst().orElse(null);
                result.put("runnerNo", runner == null ? null : runner.get("runnerNo"));
                return result;
            })
            .filter(item -> status == null || Objects.equals(store.toInt(item.get("status")), status))
            .filter(item -> store.containsText(item.get("withdrawNo"), keyword) || store.containsText(item.get("runnerNo"), keyword))
            .sorted((a, b) -> String.valueOf(b.get("createdTime")).compareTo(String.valueOf(a.get("createdTime"))))
            .collect(Collectors.toList());
        return ApiResponse.success(PageUtils.page(records, pageNum, pageSize));
    }

    @PostMapping("/api/admin/withdraws/{id}/approve")
    public ApiResponse<Void> approveWithdraw(@PathVariable Long id, HttpServletRequest request) {
        Map<String, Object> withdraw = store.getById("usr_runner_withdraw", id, "Withdraw Request");
        if (!Objects.equals(store.toInt(withdraw.get("status")), 3)) {
            withdraw.put("status", 3);
            withdraw.put("auditAdminId", currentAdminId(request));
            withdraw.put("auditTime", LocalDateTime.now());
            withdraw.put("transferTime", LocalDateTime.now());
            withdraw.put("updatedTime", LocalDateTime.now());
            store.updateRecord("usr_runner_withdraw", id, withdraw);

            Map<String, Object> account = store.listRunnerAccounts().stream()
                .filter(item -> Objects.equals(store.toLong(item.get("runnerId")), store.toLong(withdraw.get("runnerId"))))
                .findFirst()
                .orElse(null);
            if (account != null) {
                double amount = store.toDouble(withdraw.get("realAmount")) > 0 ? store.toDouble(withdraw.get("realAmount")) : store.toDouble(withdraw.get("amount"));
                account.put("totalWithdraw", store.toDouble(account.get("totalWithdraw")) + amount);
                account.put("updatedTime", LocalDateTime.now());
                store.updateRecord("usr_runner_account", store.toLong(account.get("id")), account);
            }
        }
        store.addOperLog(currentAdminId(request), "Finance Settlement", "APPROVE_WITHDRAW", request.getRequestURI(), id, true, null);
        return ApiResponse.success(null);
    }

    @PostMapping("/api/admin/withdraws/{id}/reject")
    public ApiResponse<Void> rejectWithdraw(@PathVariable Long id, @RequestBody RejectWithdrawRequest body, HttpServletRequest request) {
        Map<String, Object> withdraw = store.getById("usr_runner_withdraw", id, "提现申请");
        withdraw.put("status", 2);
        withdraw.put("rejectReason", body.rejectReason());
        withdraw.put("auditAdminId", currentAdminId(request));
        withdraw.put("auditTime", LocalDateTime.now());
        withdraw.put("updatedTime", LocalDateTime.now());
        store.updateRecord("usr_runner_withdraw", id, withdraw);
        store.addOperLog(currentAdminId(request), "财务结算", "REJECT_WITHDRAW", request.getRequestURI(), body.rejectReason(), true, null);
        return ApiResponse.success(null);
    }

    public record ApplyRefundRequest(Long paymentId, Double refundAmount, String refundReason) {
    }

    public record RejectWithdrawRequest(String rejectReason) {
    }
}
