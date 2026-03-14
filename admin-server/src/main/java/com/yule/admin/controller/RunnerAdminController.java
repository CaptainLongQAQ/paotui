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
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RunnerAdminController extends BaseAdminController {

    private final InMemoryDataStore store;

    public RunnerAdminController(InMemoryDataStore store) {
        this.store = store;
    }

    @GetMapping("/api/admin/runner-applies")
    public ApiResponse<PageResult<Map<String, Object>>> applyList(HttpServletRequest request,
                                                                  @RequestParam(required = false) Integer status,
                                                                  @RequestParam(required = false) String keyword,
                                                                  @RequestParam(required = false) Long schoolId,
                                                                  @RequestParam(defaultValue = "1") int pageNum,
                                                                  @RequestParam(defaultValue = "10") int pageSize) {
        Set<Long> campusScope = resolveCampusScope(request, store, schoolId);
        List<Map<String, Object>> records = store.listRunnerApplies().stream()
            .filter(item -> campusScope.contains(store.toLong(item.get("campusId"))))
            .filter(item -> status == null || Objects.equals(store.toInt(item.get("status")), status))
            .filter(item -> store.containsText(item.get("realName"), keyword)
                || store.containsText(item.get("phone"), keyword)
                || store.containsText(item.get("studentNo"), keyword))
            .sorted((a, b) -> String.valueOf(b.get("createdTime")).compareTo(String.valueOf(a.get("createdTime"))))
            .map(item -> enrichSchoolCampus(store, item))
            .collect(Collectors.toList());
        return ApiResponse.success(PageUtils.page(records, pageNum, pageSize));
    }

    @GetMapping("/api/admin/runner-applies/{id}")
    public ApiResponse<Map<String, Object>> applyDetail(HttpServletRequest request, @PathVariable Long id) {
        Map<String, Object> apply = store.getById("usr_runner_apply", id, "跑腿员申请");
        requireCampusScope(request, store, apply.get("campusId"), "无权查看该申请");
        Map<String, Object> result = enrichSchoolCampus(store, apply);
        result.put("userInfo", store.listUsers().stream().filter(item -> Objects.equals(store.toLong(item.get("id")), store.toLong(apply.get("userId")))).findFirst().orElse(null));
        return ApiResponse.success(result);
    }

    @PostMapping("/api/admin/runner-applies/{id}/approve")
    public ApiResponse<Void> approve(@PathVariable Long id, HttpServletRequest request) {
        Map<String, Object> apply = store.getById("usr_runner_apply", id, "跑腿员申请");
        requireCampusScope(request, store, apply.get("campusId"), "无权审核该申请");
        apply.put("status", 1);
        apply.put("auditAdminId", currentAdminId(request));
        apply.put("auditTime", LocalDateTime.now());
        apply.put("updatedTime", LocalDateTime.now());
        store.updateRecord("usr_runner_apply", id, apply);
        Long userId = store.toLong(apply.get("userId"));
        boolean exists = store.listRunners().stream().anyMatch(item -> Objects.equals(store.toLong(item.get("userId")), userId));
        if (!exists) {
            Map<String, Object> runner = store.insertRecord("usr_runner_profile", store.record(
                "userId", userId,
                "runnerNo", store.nextCode("R"),
                "campusId", apply.get("campusId"),
                "serviceStatus", 1,
                "authStatus", 1,
                "creditScore", 100,
                "totalOrderCount", 0,
                "totalIncome", 0.0,
                "goodRatingRate", 100.0,
                "avgRating", 5.0,
                "maxProcessingCount", 3,
                "lastActiveTime", LocalDateTime.now(),
                "status", 1,
                "createdTime", LocalDateTime.now(),
                "updatedTime", LocalDateTime.now(),
                "deleted", 0
            ));
            store.insertRecord("usr_runner_account", store.record(
                "runnerId", runner.get("id"),
                "availableBalance", 0.0,
                "frozenBalance", 0.0,
                "totalIncome", 0.0,
                "totalWithdraw", 0.0,
                "status", 1,
                "createdTime", LocalDateTime.now(),
                "updatedTime", LocalDateTime.now()
            ));
        }
        store.addOperLog(currentAdminId(request), "跑腿员管理", "APPROVE_RUNNER", request.getRequestURI(), id, true, null);
        return ApiResponse.success(null);
    }

    @PostMapping("/api/admin/runner-applies/{id}/reject")
    public ApiResponse<Void> reject(@PathVariable Long id, @RequestBody RejectRequest body, HttpServletRequest request) {
        Map<String, Object> apply = store.getById("usr_runner_apply", id, "跑腿员申请");
        requireCampusScope(request, store, apply.get("campusId"), "无权审核该申请");
        apply.put("status", 2);
        apply.put("rejectReason", body.rejectReason());
        apply.put("auditAdminId", currentAdminId(request));
        apply.put("auditTime", LocalDateTime.now());
        apply.put("updatedTime", LocalDateTime.now());
        store.updateRecord("usr_runner_apply", id, apply);
        store.addOperLog(currentAdminId(request), "跑腿员管理", "REJECT_RUNNER", request.getRequestURI(), body.rejectReason(), true, null);
        return ApiResponse.success(null);
    }

    @GetMapping("/api/admin/runners")
    public ApiResponse<PageResult<Map<String, Object>>> runnerList(HttpServletRequest request,
                                                                   @RequestParam(required = false) String keyword,
                                                                   @RequestParam(required = false) Integer status,
                                                                   @RequestParam(required = false) Long schoolId,
                                                                   @RequestParam(defaultValue = "1") int pageNum,
                                                                   @RequestParam(defaultValue = "10") int pageSize) {
        Set<Long> campusScope = resolveCampusScope(request, store, schoolId);
        List<Map<String, Object>> records = store.listRunners().stream()
            .filter(item -> campusScope.contains(store.toLong(item.get("campusId"))))
            .filter(item -> status == null || Objects.equals(store.toInt(item.get("status")), status))
            .map(item -> {
                Map<String, Object> result = enrichSchoolCampus(store, item);
                Map<String, Object> user = store.listUsers().stream().filter(userItem -> Objects.equals(store.toLong(userItem.get("id")), store.toLong(item.get("userId")))).findFirst().orElse(null);
                if (user != null) {
                    result.put("nickname", user.get("nickname"));
                    result.put("phone", user.get("phone"));
                }
                return result;
            })
            .filter(item -> store.containsText(item.get("runnerNo"), keyword)
                || store.containsText(item.get("nickname"), keyword)
                || store.containsText(item.get("phone"), keyword))
            .sorted((a, b) -> String.valueOf(b.get("createdTime")).compareTo(String.valueOf(a.get("createdTime"))))
            .collect(Collectors.toList());
        return ApiResponse.success(PageUtils.page(records, pageNum, pageSize));
    }

    @GetMapping("/api/admin/runners/{id}")
    public ApiResponse<Map<String, Object>> runnerDetail(HttpServletRequest request, @PathVariable Long id) {
        Map<String, Object> runner = store.getById("usr_runner_profile", id, "跑腿员");
        requireCampusScope(request, store, runner.get("campusId"), "无权查看该跑腿员");
        Map<String, Object> result = enrichSchoolCampus(store, runner);
        result.put("userInfo", store.listUsers().stream().filter(item -> Objects.equals(store.toLong(item.get("id")), store.toLong(runner.get("userId")))).findFirst().orElse(null));
        result.put("accountInfo", store.listRunnerAccounts().stream().filter(item -> Objects.equals(store.toLong(item.get("runnerId")), id)).findFirst().orElse(null));
        result.put("withdrawRecords", store.listWithdraws().stream().filter(item -> Objects.equals(store.toLong(item.get("runnerId")), id)).toList());
        result.put("punishments", store.listRunnerPunishments().stream().filter(item -> Objects.equals(store.toLong(item.get("runnerId")), id)).toList());
        return ApiResponse.success(result);
    }

    @PutMapping("/api/admin/runners/{id}/service-status")
    public ApiResponse<Void> updateServiceStatus(@PathVariable Long id, @RequestParam Integer serviceStatus, HttpServletRequest request) {
        Map<String, Object> runner = store.getById("usr_runner_profile", id, "跑腿员");
        requireCampusScope(request, store, runner.get("campusId"), "无权操作该跑腿员");
        runner.put("serviceStatus", serviceStatus);
        runner.put("updatedTime", LocalDateTime.now());
        store.updateRecord("usr_runner_profile", id, runner);
        store.addOperLog(currentAdminId(request), "跑腿员管理", "UPDATE_RUNNER_STATUS", request.getRequestURI(), serviceStatus, true, null);
        return ApiResponse.success(null);
    }

    @PostMapping("/api/admin/runners/{id}/punish")
    public ApiResponse<Void> punish(@PathVariable Long id, @RequestBody PunishRequest body, HttpServletRequest request) {
        Map<String, Object> runner = store.getById("usr_runner_profile", id, "跑腿员");
        requireCampusScope(request, store, runner.get("campusId"), "无权操作该跑腿员");
        store.insertRecord("usr_runner_punish", store.record(
            "runnerId", id,
            "punishType", body.punishType(),
            "scoreDelta", body.scoreDelta(),
            "amount", body.amount(),
            "remark", body.remark(),
            "createdTime", LocalDateTime.now()
        ));
        runner.put("creditScore", Math.max(0, store.toInt(runner.get("creditScore")) - body.scoreDelta()));
        if ("封禁".equals(body.punishType())) {
            runner.put("status", 0);
            runner.put("serviceStatus", 0);
        }
        runner.put("updatedTime", LocalDateTime.now());
        store.updateRecord("usr_runner_profile", id, runner);
        store.addOperLog(currentAdminId(request), "跑腿员管理", "PUNISH_RUNNER", request.getRequestURI(), body.remark(), true, null);
        return ApiResponse.success(null);
    }

    public record RejectRequest(String rejectReason) {
    }

    public record PunishRequest(String punishType, Integer scoreDelta, Double amount, String remark) {
    }
}
