package com.dukaanx.reports.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class SalesSummaryReport {

    private LocalDate startDate;
    private LocalDate endDate;
    private BigDecimal totalSales;
    private long invoiceCount;
    private BigDecimal totalDiscount;
    private BigDecimal totalGst;
    private BigDecimal totalCollected;
    private BigDecimal totalOutstanding;
    private List<DailySalesEntry> dailyBreakdown;

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class DailySalesEntry {
        private LocalDate date;
        private BigDecimal amount;
        private long count;
    }
}
