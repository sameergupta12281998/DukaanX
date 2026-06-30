package com.dukaanx.reports.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class ExpenseSummaryReport {

    private LocalDate startDate;
    private LocalDate endDate;
    private BigDecimal totalExpenses;
    private long expenseCount;
    private Map<String, BigDecimal> byCategory;
    private List<String> topCategories;
}
