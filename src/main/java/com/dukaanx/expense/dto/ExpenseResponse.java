package com.dukaanx.expense.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class ExpenseResponse {

    private UUID id;
    private UUID categoryId;
    private String categoryName;
    private String description;
    private BigDecimal amount;
    private String paymentMode;
    private LocalDate expenseDate;
    private String receiptUrl;
    private String notes;
    private Instant createdAt;
}
