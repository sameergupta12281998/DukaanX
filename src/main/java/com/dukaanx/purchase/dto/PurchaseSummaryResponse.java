package com.dukaanx.purchase.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class PurchaseSummaryResponse {

    private UUID id;
    private String purchaseNumber;
    private String supplierName;
    private LocalDate purchaseDate;
    private BigDecimal grandTotal;
    private BigDecimal paidAmount;
    private BigDecimal balanceAmount;
    private String status;
    private int itemCount;
    private Instant createdAt;
}
