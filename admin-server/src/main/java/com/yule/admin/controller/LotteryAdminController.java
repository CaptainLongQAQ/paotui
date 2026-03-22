package com.yule.admin.controller;

import com.yule.admin.common.ApiResponse;
import com.yule.admin.dto.lottery.admin.LotteryManualAdjustRequestDTO;
import com.yule.admin.service.lottery.LotteryAdminService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/lottery")
public class LotteryAdminController extends BaseAdminController {

    private final LotteryAdminService lotteryAdminService;

    public LotteryAdminController(LotteryAdminService lotteryAdminService) {
        this.lotteryAdminService = lotteryAdminService;
    }

    @GetMapping("/activities")
    public ApiResponse<List<Map<String, Object>>> activities(HttpServletRequest request,
                                                             @RequestParam(required = false) String keyword,
                                                             @RequestParam(required = false) Integer status,
                                                             @RequestParam(required = false) Long schoolId,
                                                             @RequestParam(required = false) Long campusId) {
        return ApiResponse.success(lotteryAdminService.activities(currentSession(request), keyword, status, schoolId, campusId));
    }

    @PostMapping("/activities")
    public ApiResponse<Map<String, Object>> createActivity(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        return ApiResponse.success(lotteryAdminService.createActivity(currentSession(request), body, request.getRequestURI()));
    }

    @PutMapping("/activities/{id}")
    public ApiResponse<Map<String, Object>> updateActivity(@PathVariable Long id,
                                                           @RequestBody Map<String, Object> body,
                                                           HttpServletRequest request) {
        return ApiResponse.success(lotteryAdminService.updateActivity(currentSession(request), id, body, request.getRequestURI()));
    }

    @DeleteMapping("/activities/{id}")
    public ApiResponse<Void> deleteActivity(@PathVariable Long id, HttpServletRequest request) {
        lotteryAdminService.deleteActivity(currentSession(request), id, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @GetMapping("/prizes")
    public ApiResponse<List<Map<String, Object>>> prizes(HttpServletRequest request, @RequestParam Long activityId) {
        return ApiResponse.success(lotteryAdminService.prizes(currentSession(request), activityId));
    }

    @PostMapping("/prizes")
    public ApiResponse<Map<String, Object>> createPrize(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        return ApiResponse.success(lotteryAdminService.createPrize(currentSession(request), body, request.getRequestURI()));
    }

    @PutMapping("/prizes/{id}")
    public ApiResponse<Map<String, Object>> updatePrize(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        return ApiResponse.success(lotteryAdminService.updatePrize(currentSession(request), id, body, request.getRequestURI()));
    }

    @DeleteMapping("/prizes/{id}")
    public ApiResponse<Void> deletePrize(@PathVariable Long id, HttpServletRequest request) {
        lotteryAdminService.deletePrize(currentSession(request), id, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @GetMapping("/draw-records")
    public ApiResponse<List<Map<String, Object>>> drawRecords(HttpServletRequest request,
                                                              @RequestParam(required = false) Long activityId,
                                                              @RequestParam(required = false) Long userId) {
        return ApiResponse.success(lotteryAdminService.drawRecords(currentSession(request), activityId, userId));
    }

    @GetMapping("/point-ledgers")
    public ApiResponse<List<Map<String, Object>>> pointLedgers(HttpServletRequest request,
                                                               @RequestParam(required = false) Long userId,
                                                               @RequestParam(required = false) String bizType) {
        return ApiResponse.success(lotteryAdminService.pointLedgers(currentSession(request), userId, bizType));
    }

    @PostMapping("/points/manual-adjust")
    public ApiResponse<Map<String, Object>> manualAdjust(@RequestBody LotteryManualAdjustRequestDTO body, HttpServletRequest request) {
        return ApiResponse.success(lotteryAdminService.manualAdjust(currentSession(request), body, request.getRequestURI()));
    }

    @GetMapping("/rules")
    public ApiResponse<Map<String, Object>> rules() {
        return ApiResponse.success(lotteryAdminService.rules());
    }

    @PutMapping("/rules")
    public ApiResponse<Map<String, Object>> updateRules(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        return ApiResponse.success(lotteryAdminService.updateRules(currentSession(request), body, request.getRequestURI()));
    }
}
