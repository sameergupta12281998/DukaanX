package com.dukaanx.inventory.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
public class StockHistoryResponse {

    private UUID id;
    private UUID productId;
    private String productName;
    private String type;
    private BigDecimal quantity;
    private BigDecimal stockBefore;
    private BigDecimal stockAfter;
    private String referenceType;
    private UUID referenceId;
    private String note;
    private String createdBy;
    private Instant createdAt;
}
