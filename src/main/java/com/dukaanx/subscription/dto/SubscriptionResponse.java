package com.dukaanx.subscription.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SubscriptionResponse {

    private UUID id;
    private UUID shopId;
    private SubscriptionPlanResponse plan;
    private String status;
    private LocalDate startDate;
    private LocalDate endDate;
    private LocalDate trialEndDate;
    private boolean autoRenew;
    private boolean active;
    private int daysRemaining;
    private boolean expired;
    private Instant createdAt;
    private Instant updatedAt;
}
