package com.dukaanx.shop.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ShopResponse {

    private UUID id;
    private UUID userId;
    private String shopName;
    private String ownerName;
    private String businessName;
    private String gstNumber;
    private String panNumber;
    private String email;
    private String mobile;
    private String address;
    private String city;
    private String state;
    private String pincode;
    private String logoUrl;
    private String currency;
    private String timezone;
    private String invoicePrefix;
    private Long invoiceCounter;
    private String status;
    private boolean loyaltyEnabled;
    private BigDecimal loyaltyRupeesPerPoint;
    private Instant createdAt;
    private Instant updatedAt;
}
