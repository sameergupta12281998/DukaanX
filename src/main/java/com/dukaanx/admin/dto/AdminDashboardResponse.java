package com.dukaanx.admin.dto;

import lombok.*;

import java.math.BigDecimal;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class AdminDashboardResponse {

    private long totalUsers;
    private long totalShops;
    private long activeSubscriptions;
    private long trialSubscriptions;
    private long expiredSubscriptions;
    private BigDecimal totalRevenue;
    private long totalInvoicesAllShops;
}
