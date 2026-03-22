package com.yule.admin.service.dashboard.impl;

import com.yule.admin.dto.dashboard.DashboardOverviewDTO;
import com.yule.admin.dto.dashboard.DashboardServiceDistributionDTO;
import com.yule.admin.dto.dashboard.DashboardTrendPointDTO;
import com.yule.admin.mapper.dashboard.DashboardMapper;
import com.yule.admin.security.AdminSession;
import com.yule.admin.service.dashboard.DashboardService;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class DashboardServiceImpl implements DashboardService {

    private final DashboardMapper dashboardMapper;

    public DashboardServiceImpl(DashboardMapper dashboardMapper) {
        this.dashboardMapper = dashboardMapper;
    }

    @Override
    public DashboardOverviewDTO overview(AdminSession session, Long schoolId) {
        Set<Long> campusScope = resolveCampusScope(session, schoolId);
        long activeRunnerCount = dashboardMapper.listRunners().stream()
            .filter(item -> inScope(item.get("campusId"), campusScope))
            .filter(item -> dashboardMapper.toInt(item.get("serviceStatus")) == 1 && dashboardMapper.toInt(item.get("status")) == 1)
            .count();
        long waitingAuditCount = dashboardMapper.listRunnerApplies().stream()
            .filter(item -> inScope(item.get("campusId"), campusScope))
            .filter(item -> dashboardMapper.toInt(item.get("status")) == 0)
            .count();
        long waitingComplaintCount = dashboardMapper.listComplaints().stream()
            .filter(item -> {
                Long orderId = dashboardMapper.toLong(item.get("orderId"));
                Map<String, Object> order = dashboardMapper.listOrders().stream().filter(row -> dashboardMapper.toLong(row.get("id")).equals(orderId)).findFirst().orElse(null);
                return order != null && inScope(order.get("campusId"), campusScope) && dashboardMapper.toInt(item.get("status")) < 2;
            })
            .count();
        long todayOrderCount = dashboardMapper.listOrders().stream()
            .filter(item -> inScope(item.get("campusId"), campusScope))
            .filter(item -> {
                var time = dashboardMapper.toLocalDateTime(item.get("createdTime"));
                return time != null && time.toLocalDate().equals(LocalDate.now());
            }).count();
        double todayRevenue = dashboardMapper.listPayments().stream()
            .filter(item -> dashboardMapper.toInt(item.get("payStatus")) == 1)
            .filter(item -> {
                Long orderId = dashboardMapper.toLong(item.get("orderId"));
                Map<String, Object> order = dashboardMapper.listOrders().stream().filter(row -> dashboardMapper.toLong(row.get("id")).equals(orderId)).findFirst().orElse(null);
                if (order == null || !inScope(order.get("campusId"), campusScope)) {
                    return false;
                }
                var time = dashboardMapper.toLocalDateTime(item.get("createdTime"));
                return time != null && time.toLocalDate().equals(LocalDate.now());
            })
            .mapToDouble(item -> dashboardMapper.toDouble(item.get("payAmount")))
            .sum();
        double totalRevenue = dashboardMapper.listPayments().stream()
            .filter(item -> dashboardMapper.toInt(item.get("payStatus")) == 1)
            .filter(item -> {
                Long orderId = dashboardMapper.toLong(item.get("orderId"));
                Map<String, Object> order = dashboardMapper.listOrders().stream().filter(row -> dashboardMapper.toLong(row.get("id")).equals(orderId)).findFirst().orElse(null);
                return order != null && inScope(order.get("campusId"), campusScope);
            })
            .mapToDouble(item -> dashboardMapper.toDouble(item.get("payAmount")))
            .sum();
        long totalUserCount = dashboardMapper.listUsers().stream()
            .filter(item -> inScope(item.get("campusId"), campusScope))
            .count();
        return new DashboardOverviewDTO(
            todayOrderCount,
            todayRevenue,
            totalRevenue,
            activeRunnerCount,
            waitingAuditCount,
            waitingComplaintCount,
            totalUserCount
        );
    }

    @Override
    public List<DashboardTrendPointDTO> orderTrend(AdminSession session, Long schoolId) {
        Set<Long> campusScope = resolveCampusScope(session, schoolId);
        return java.util.stream.IntStream.rangeClosed(0, 6)
            .mapToObj(index -> LocalDate.now().minusDays(6L - index))
            .map(targetDate -> {
                long count = dashboardMapper.listOrders().stream()
                    .filter(item -> inScope(item.get("campusId"), campusScope))
                    .filter(item -> {
                        var time = dashboardMapper.toLocalDateTime(item.get("createdTime"));
                        return time != null && time.toLocalDate().equals(targetDate);
                    })
                    .count();
                return new DashboardTrendPointDTO(targetDate.toString(), count);
            })
            .toList();
    }

    @Override
    public List<DashboardTrendPointDTO> revenueTrend(AdminSession session, Long schoolId) {
        Set<Long> campusScope = resolveCampusScope(session, schoolId);
        return java.util.stream.IntStream.rangeClosed(0, 6)
            .mapToObj(index -> LocalDate.now().minusDays(6L - index))
            .map(targetDate -> {
                double amount = dashboardMapper.listPayments().stream()
                    .filter(item -> dashboardMapper.toInt(item.get("payStatus")) == 1)
                    .filter(item -> {
                        Long orderId = dashboardMapper.toLong(item.get("orderId"));
                        Map<String, Object> order = dashboardMapper.listOrders().stream().filter(row -> dashboardMapper.toLong(row.get("id")).equals(orderId)).findFirst().orElse(null);
                        if (order == null || !inScope(order.get("campusId"), campusScope)) {
                            return false;
                        }
                        var time = dashboardMapper.toLocalDateTime(item.get("createdTime"));
                        return time != null && time.toLocalDate().equals(targetDate);
                    })
                    .mapToDouble(item -> dashboardMapper.toDouble(item.get("payAmount")))
                    .sum();
                return new DashboardTrendPointDTO(targetDate.toString(), amount);
            })
            .toList();
    }

    @Override
    public List<DashboardServiceDistributionDTO> serviceDistribution(AdminSession session, Long schoolId) {
        Set<Long> campusScope = resolveCampusScope(session, schoolId);
        return dashboardMapper.listServiceTypes().stream()
            .map(item -> {
                long count = dashboardMapper.listOrders().stream()
                    .filter(order -> inScope(order.get("campusId"), campusScope))
                    .filter(order -> dashboardMapper.toLong(order.get("serviceTypeId")).equals(dashboardMapper.toLong(item.get("id"))))
                    .count();
                return new DashboardServiceDistributionDTO(String.valueOf(item.get("serviceName")), count);
            })
            .toList();
    }

    private Set<Long> resolveCampusScope(AdminSession session, Long schoolId) {
        return dashboardMapper.resolveCampusScope(session.superAdmin(), session.schoolId(), schoolId);
    }

    private boolean inScope(Object campusId, Set<Long> campusScope) {
        Long id = dashboardMapper.toLong(campusId);
        return id != null && campusScope.contains(id);
    }
}
