package com.yule.admin.service.runner;

import com.yule.admin.common.ApiResponse;
import com.yule.admin.dto.runner.app.AppRunnerApplyRequestDTO;
import com.yule.admin.dto.runner.app.AppRunnerOrderActionRequestDTO;
import com.yule.admin.dto.runner.app.AppRunnerUpdateServiceStatusRequestDTO;
import com.yule.admin.dto.runner.app.AppRunnerWithdrawRequestDTO;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

public interface AppRunnerService {

    ApiResponse<Map<String, Object>> status(HttpServletRequest request);

    ApiResponse<Map<String, Object>> apply(HttpServletRequest request, AppRunnerApplyRequestDTO body);

    ApiResponse<Map<String, Object>> applyDetail(HttpServletRequest request);

    ApiResponse<List<Map<String, Object>>> orderHall(HttpServletRequest request);

    ApiResponse<Map<String, Object>> hallOrderDetail(HttpServletRequest request, Long orderId);

    ApiResponse<Map<String, Object>> acceptOrder(HttpServletRequest request, Long orderId);

    ApiResponse<List<Map<String, Object>>> myOrders(HttpServletRequest request);

    ApiResponse<Map<String, Object>> myOrderDetail(HttpServletRequest request, Long orderId);

    ApiResponse<Map<String, Object>> updateOrder(HttpServletRequest request, Long orderId, String action, AppRunnerOrderActionRequestDTO body);

    ApiResponse<Map<String, Object>> incomeOverview(HttpServletRequest request);

    ApiResponse<List<Map<String, Object>>> incomeList(HttpServletRequest request);

    ApiResponse<Map<String, Object>> applyWithdraw(HttpServletRequest request, AppRunnerWithdrawRequestDTO body);

    ApiResponse<Map<String, Object>> profile(HttpServletRequest request);

    ApiResponse<Map<String, Object>> updateServiceStatus(HttpServletRequest request, AppRunnerUpdateServiceStatusRequestDTO body);

    ApiResponse<List<Map<String, Object>>> comments(HttpServletRequest request);
}
