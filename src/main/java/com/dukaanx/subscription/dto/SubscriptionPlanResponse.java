package com.dukaanx.subscription.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.UUID;

@Getter
@Builder
public class SubscriptionPlanResponse {

    private UUID id;
    private String name;
    private BigDecimal price;
    private String currency;
    private int durationDays;
    private String description;
}
