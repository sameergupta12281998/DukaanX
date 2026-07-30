package com.dukaanx.billing.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class EstimateResponse {

    private UUID id;
    private String estimateNumber;
    private UUID customerId;
    private String customerName;
    private String customerMobile;
    private String placeOfSupply;
    private LocalDate estimateDate;
    private LocalDate validUntil;
    private BigDecimal subtotal;
    private BigDecimal discountAmount;
    private BigDecimal totalGst;
    private BigDecimal grandTotal;
    private String status;
    private boolean gstInvoice;
    private UUID convertedToInvoiceId;
    private String notes;
    private int itemCount;
    private List<InvoiceItemResponse> items;
    private Instant createdAt;
    private Instant updatedAt;
}
