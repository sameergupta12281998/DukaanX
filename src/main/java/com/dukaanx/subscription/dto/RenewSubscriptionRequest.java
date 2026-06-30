package com.dukaanx.subscription.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class RenewSubscriptionRequest {

    @NotNull(message = "Plan ID is required")
    private UUID planId;
}
