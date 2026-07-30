package com.dukaanx.purchase.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
public class PurchaseReturnItemRequest {

    @NotNull
    private UUID purchaseItemId;

    @NotNull
    @Positive
    private BigDecimal quantity;
}
