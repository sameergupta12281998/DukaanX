package com.dukaanx.customer.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class CustomerResponse {

    private UUID id;
    private UUID shopId;
    private String name;
    private String mobile;
    private String email;
    private String address;
    private String city;
    private String state;
    private String pincode;
    private String gstNumber;
    private String notes;
    private BigDecimal totalPurchase;
    private BigDecimal outstandingBalance;
    private int visitCount;
    private int loyaltyPoints;
    private boolean active;
    private Instant createdAt;
    private Instant updatedAt;
}
