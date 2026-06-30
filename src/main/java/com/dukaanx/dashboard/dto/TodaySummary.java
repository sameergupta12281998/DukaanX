package com.dukaanx.dashboard.dto;

import lombok.*;

import java.math.BigDecimal;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class TodaySummary {

    private BigDecimal totalSales;
    private long invoiceCount;
    private BigDecimal totalPurchases;
    private long purchaseCount;
    private BigDecimal totalExpenses;
    private long expenseCount;
    private BigDecimal netRevenue; // totalSales - totalPurchases - totalExpenses
}
