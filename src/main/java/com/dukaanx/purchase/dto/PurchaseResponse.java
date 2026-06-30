package com.dukaanx.purchase.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class PurchaseResponse {

    private UUID id;
    private String purchaseNumber;
    private UUID supplierId;
    private String supplierName;
    private String supplierMobile;
    private LocalDate purchaseDate;
    private BigDecimal subtotal;
    private BigDecimal totalGst;
    private BigDecimal grandTotal;
    private BigDecimal paidAmount;
    private BigDecimal balanceAmount;
    private String paymentMode;
    private String status;
    private String notes;
    private int itemCount;
    private List<PurchaseItemResponse> items;
    private Instant createdAt;
    private Instant updatedAt;
}
