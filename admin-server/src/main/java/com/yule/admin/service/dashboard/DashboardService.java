package com.yule.admin.service.dashboard;

import com.yule.admin.dto.dashboard.DashboardOverviewDTO;
import com.yule.admin.dto.dashboard.DashboardServiceDistributionDTO;
import com.yule.admin.dto.dashboard.DashboardTrendPointDTO;
import com.yule.admin.security.AdminSession;
import java.util.List;

public interface DashboardService {

    DashboardOverviewDTO overview(AdminSession session, Long schoolId);

    List<DashboardTrendPointDTO> orderTrend(AdminSession session, Long schoolId);

    List<DashboardTrendPointDTO> revenueTrend(AdminSession session, Long schoolId);

    List<DashboardServiceDistributionDTO> serviceDistribution(AdminSession session, Long schoolId);
}

