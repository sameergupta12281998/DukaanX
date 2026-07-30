package com.dukaanx.reports.dto;

import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.util.List;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class DeletedBillsReport {

    private LocalDate startDate;
    private LocalDate endDate;
    private long deletedCount;
    private BigDecimal totalAmount;
    private List<DeletedBillEntry> bills;

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class DeletedBillEntry {
        private String invoiceNumber;
        private String customerName;
        private BigDecimal grandTotal;
        private String deletionReason;
        private LocalDateTime deletedAt;
    }
}
