package com.dukaanx.dashboard.dto;

import lombok.*;

import java.math.BigDecimal;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class OutstandingsSummary {

    private BigDecimal totalCustomerOutstanding; // receivable
    private long customersWithOutstanding;
    private BigDecimal totalSupplierOutstanding; // payable
    private long suppliersWithOutstanding;
}
