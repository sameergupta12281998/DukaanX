package com.dukaanx.shop.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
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
    private Instant createdAt;
    private Instant updatedAt;
}
