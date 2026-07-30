package com.dukaanx.purchase.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class PurchaseReturnResponse {

    private UUID id;
    private String returnNumber;
    private UUID purchaseId;
    private String purchaseNumber;
    private UUID supplierId;
    private String supplierName;
    private LocalDate returnDate;
    private String reason;
    private BigDecimal subtotal;
    private BigDecimal totalGst;
    private BigDecimal grandTotal;
    private int itemCount;
    private List<PurchaseReturnItemResponse> items;
    private Instant createdAt;
    private Instant updatedAt;
}
