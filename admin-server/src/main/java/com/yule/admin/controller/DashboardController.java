package com.yule.admin.controller;

import com.yule.admin.common.ApiResponse;
import com.yule.admin.dto.dashboard.DashboardOverviewDTO;
import com.yule.admin.dto.dashboard.DashboardServiceDistributionDTO;
import com.yule.admin.dto.dashboard.DashboardTrendPointDTO;
import com.yule.admin.service.dashboard.DashboardService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/dashboard")
public class DashboardController extends BaseAdminController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/overview")
    public ApiResponse<DashboardOverviewDTO> overview(HttpServletRequest request,
                                                      @RequestParam(required = false) Long schoolId) {
        return ApiResponse.success(dashboardService.overview(currentSession(request), schoolId));
    }

    @GetMapping("/order-trend")
    public ApiResponse<List<DashboardTrendPointDTO>> orderTrend(HttpServletRequest request,
                                                                @RequestParam(required = false) Long schoolId) {
        return ApiResponse.success(dashboardService.orderTrend(currentSession(request), schoolId));
    }

    @GetMapping("/revenue-trend")
    public ApiResponse<List<DashboardTrendPointDTO>> revenueTrend(HttpServletRequest request,
                                                                  @RequestParam(required = false) Long schoolId) {
        return ApiResponse.success(dashboardService.revenueTrend(currentSession(request), schoolId));
    }

    @GetMapping("/service-distribution")
    public ApiResponse<List<DashboardServiceDistributionDTO>> serviceDistribution(HttpServletRequest request,
                                                                                  @RequestParam(required = false) Long schoolId) {
        return ApiResponse.success(dashboardService.serviceDistribution(currentSession(request), schoolId));
    }
}

