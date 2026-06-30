package com.dukaanx.customer.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class RecordPaymentRequest {

    @NotNull
    @Positive
    private BigDecimal amount;

    @NotBlank
    private String paymentMode; // CASH, UPI, CARD, BANK_TRANSFER, CHEQUE

    @Size(max = 500)
    private String description;

    @NotNull
    @PastOrPresent
    private LocalDate transactionDate;
}
