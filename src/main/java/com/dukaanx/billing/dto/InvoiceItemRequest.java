package com.dukaanx.billing.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
public class InvoiceItemRequest {

    private UUID productId;

    @NotBlank
    @Size(max = 200)
    private String productName;

    @NotBlank
    private String unit;

    private String barcode;

    @NotNull
    @Positive
    private BigDecimal quantity;

    @NotNull
    @PositiveOrZero
    private BigDecimal unitPrice;

    @PositiveOrZero
    @DecimalMax("100.00")
    private BigDecimal discountPercent = BigDecimal.ZERO;

    @PositiveOrZero
    private BigDecimal gstPercent = BigDecimal.ZERO;
}
