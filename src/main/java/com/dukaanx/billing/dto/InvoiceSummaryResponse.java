package com.dukaanx.billing.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class InvoiceSummaryResponse {

    private UUID id;
    private String invoiceNumber;
    private String customerName;
    private String customerMobile;
    private LocalDate invoiceDate;
    private BigDecimal grandTotal;
    private BigDecimal paidAmount;
    private BigDecimal balanceAmount;
    private String status;
    private boolean gstInvoice;
    private int itemCount;
    private Instant createdAt;
}
