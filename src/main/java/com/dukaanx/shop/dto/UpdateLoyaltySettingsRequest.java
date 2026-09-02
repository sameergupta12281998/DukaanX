package com.dukaanx.shop.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class UpdateLoyaltySettingsRequest {

    private boolean loyaltyEnabled;

    @NotNull(message = "Rupees per point is required")
    @Positive(message = "Rupees per point must be greater than 0")
    private BigDecimal loyaltyRupeesPerPoint;
}
