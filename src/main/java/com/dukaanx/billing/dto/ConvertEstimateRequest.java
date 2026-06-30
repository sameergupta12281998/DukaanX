package com.dukaanx.billing.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class ConvertEstimateRequest {

    @NotNull
    @PositiveOrZero
    private BigDecimal paidAmount;

    @NotBlank
    private String paymentMode;

    @NotNull
    private LocalDate invoiceDate;
}
