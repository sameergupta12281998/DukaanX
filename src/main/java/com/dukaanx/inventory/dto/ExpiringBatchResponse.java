package com.dukaanx.inventory.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Getter
@Builder
public class ExpiringBatchResponse {
    private UUID batchId;
    private UUID productId;
    private String productName;
    private String batchNumber;
    private LocalDate expiryDate;
    private BigDecimal quantity;
    private long daysRemaining;
}
