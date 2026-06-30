package com.dukaanx.shop.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ShopSummaryResponse {

    private UUID id;
    private String shopName;
    private String ownerName;
    private String mobile;
    private String email;
    private String status;
    private String subscriptionStatus;
    private Instant subscriptionEndDate;
    private Instant createdAt;
}
