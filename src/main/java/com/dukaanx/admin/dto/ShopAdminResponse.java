package com.dukaanx.admin.dto;

import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class ShopAdminResponse {

    private UUID shopId;
    private String shopName;
    private String ownerName;
    private String mobile;
    private String email;
    private String city;
    private String subscriptionStatus;
    private String subscriptionPlan;
    private Instant createdAt;
}
