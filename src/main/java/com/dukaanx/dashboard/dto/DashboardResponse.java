package com.dukaanx.dashboard.dto;

import lombok.*;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class DashboardResponse {

    private TodaySummary today;
    private TodaySummary currentMonth;
    private OutstandingsSummary outstandings;
    private RecentActivity recentActivity;
}
