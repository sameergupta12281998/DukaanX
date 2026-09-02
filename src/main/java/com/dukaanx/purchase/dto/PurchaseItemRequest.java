package com.dukaanx.purchase.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Data
public class PurchaseItemRequest {

    private UUID productId;

    @NotBlank @Size(max = 200)
    private String productName;

    @NotBlank
    private String unit;

    @NotNull @Positive
    private BigDecimal quantity;

    @NotNull @PositiveOrZero
    private BigDecimal unitPrice;

    @PositiveOrZero
    private BigDecimal gstPercent = BigDecimal.ZERO;

    @Size(max = 100)
    private String batchNumber;

    private LocalDate expiryDate;
}
