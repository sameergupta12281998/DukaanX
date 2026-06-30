package com.dukaanx.customer.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class LedgerEntryResponse {

    private UUID id;
    private String transactionType;
    private BigDecimal amount;
    private BigDecimal balance;
    private String description;
    private String referenceType;
    private UUID referenceId;
    private String paymentMode;
    private LocalDate transactionDate;
    private LocalDateTime createdAt;
}
