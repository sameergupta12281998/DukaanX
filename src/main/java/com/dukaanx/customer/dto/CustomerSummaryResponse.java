package com.dukaanx.customer.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class CustomerSummaryResponse {

    private UUID id;
    private String name;
    private String mobile;
    private String email;
    private String city;
    private BigDecimal totalPurchase;
    private BigDecimal outstandingBalance;
    private int visitCount;
    private int loyaltyPoints;
    private Instant createdAt;
}
