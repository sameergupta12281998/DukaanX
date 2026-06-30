package com.dukaanx.reports.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class PurchaseSummaryReport {

    private LocalDate startDate;
    private LocalDate endDate;
    private BigDecimal totalPurchases;
    private long purchaseCount;
    private BigDecimal totalGst;
    private BigDecimal totalPaid;
    private BigDecimal totalOutstanding;
}
