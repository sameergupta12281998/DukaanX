package com.dukaanx.purchase.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Data
public class PurchaseRequest {

    private UUID supplierId;

    @Size(max = 150)
    private String supplierName;

    @Size(max = 15)
    private String supplierMobile;

    @NotNull
    private LocalDate purchaseDate;

    @NotBlank
    private String paymentMode;

    @NotNull @PositiveOrZero
    private BigDecimal paidAmount;

    @Size(max = 1000)
    private String notes;

    @NotEmpty @Valid
    private List<PurchaseItemRequest> items;
}
