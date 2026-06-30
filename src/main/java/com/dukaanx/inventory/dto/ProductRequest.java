package com.dukaanx.inventory.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

@Getter
@Setter
public class ProductRequest {

    @NotBlank(message = "Product name is required")
    @Size(min = 1, max = 200, message = "Product name must be between 1 and 200 characters")
    private String name;

    @Size(max = 1000)
    private String description;

    @Size(max = 100, message = "SKU must not exceed 100 characters")
    private String sku;

    @Size(max = 100, message = "Barcode must not exceed 100 characters")
    private String barcode;

    @NotNull(message = "Purchase price is required")
    @DecimalMin(value = "0.0", inclusive = true, message = "Purchase price cannot be negative")
    @Digits(integer = 10, fraction = 2, message = "Invalid purchase price format")
    private BigDecimal purchasePrice;

    @NotNull(message = "Selling price is required")
    @DecimalMin(value = "0.0", inclusive = true, message = "Selling price cannot be negative")
    @Digits(integer = 10, fraction = 2, message = "Invalid selling price format")
    private BigDecimal sellingPrice;

    @DecimalMin(value = "0.0", inclusive = true, message = "MRP cannot be negative")
    private BigDecimal mrp;

    @NotNull(message = "GST percentage is required")
    @DecimalMin(value = "0.0", message = "GST cannot be negative")
    @DecimalMax(value = "28.0", message = "GST cannot exceed 28%")
    private BigDecimal gstPercentage;

    @Size(max = 20)
    private String hsnCode;

    @NotBlank(message = "Unit is required")
    @Size(max = 20)
    private String unit;

    @DecimalMin(value = "0.0", message = "Opening stock cannot be negative")
    private BigDecimal openingStock;

    @DecimalMin(value = "0.0", message = "Low stock alert cannot be negative")
    private BigDecimal lowStockAlert;

    private UUID categoryId;

    private UUID brandId;
}
