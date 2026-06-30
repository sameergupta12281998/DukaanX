package com.dukaanx.billing.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class RecordInvoicePaymentRequest {

    @NotNull
    @Positive
    private BigDecimal amount;

    @NotBlank
    private String paymentMode;
}
