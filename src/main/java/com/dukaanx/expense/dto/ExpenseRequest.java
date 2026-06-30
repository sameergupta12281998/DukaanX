package com.dukaanx.expense.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Data
public class ExpenseRequest {

    @NotNull
    private UUID categoryId;

    @NotBlank @Size(max = 500)
    private String description;

    @NotNull @Positive
    private BigDecimal amount;

    @NotBlank
    private String paymentMode; // CASH, UPI, CARD, BANK_TRANSFER, CHEQUE

    @NotNull @PastOrPresent
    private LocalDate expenseDate;

    @Size(max = 1000)
    private String notes;
}
