package com.yule.admin.dto.dashboard;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(fluent = true)
@JsonAutoDetect(fieldVisibility = JsonAutoDetect.Visibility.ANY)
public class DashboardOverviewDTO {

    private long todayOrderCount;
    private double todayRevenue;
    private double totalRevenue;
    private long activeRunnerCount;
    private long waitingAuditCount;
    private long waitingComplaintCount;
    private long totalUserCount;
}
