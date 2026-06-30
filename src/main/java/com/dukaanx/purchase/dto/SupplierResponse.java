package com.dukaanx.purchase.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class SupplierResponse {

    private UUID id;
    private String name;
    private String contactPerson;
    private String mobile;
    private String email;
    private String address;
    private String gstNumber;
    private BigDecimal outstandingPayable;
    private boolean active;
    private Instant createdAt;
    private Instant updatedAt;
}
