package com.dukaanx.billing.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Data
public class EstimateRequest {

    private UUID customerId;

    @Size(max = 150)
    private String customerName;

    @Size(max = 15)
    private String customerMobile;

    @Size(max = 100)
    private String placeOfSupply;

    @NotNull
    private LocalDate estimateDate;

    private LocalDate validUntil;

    private boolean gstInvoice = false;

    @Size(max = 1000)
    private String notes;

    @NotEmpty
    @Valid
    private List<InvoiceItemRequest> items;
}
