package com.dukaanx.inventory.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ProductResponse {

    private UUID id;
    private UUID shopId;
    private String name;
    private String description;
    private String sku;
    private String barcode;
    private BigDecimal purchasePrice;
    private BigDecimal sellingPrice;
    private BigDecimal mrp;
    private BigDecimal gstPercentage;
    private String hsnCode;
    private String unit;
    private BigDecimal stock;
    private BigDecimal lowStockAlert;
    private boolean lowStock;
    private String imageUrl;
    private boolean active;
    private UUID categoryId;
    private String categoryName;
    private UUID brandId;
    private String brandName;
    private Instant createdAt;
    private Instant updatedAt;
}
