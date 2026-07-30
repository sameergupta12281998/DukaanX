package com.dukaanx.billing.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Data
public class InvoiceRequest {

    private UUID customerId;

    @Size(max = 150)
    private String customerName;

    @Size(max = 15)
    private String customerMobile;

    @Pattern(regexp = "^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][1-9A-Z]Z[0-9A-Z]$",
            message = "Invalid GST number format")
    private String customerGst;

    @Size(max = 100)
    private String placeOfSupply;

    @NotNull
    private LocalDate invoiceDate;

    private LocalDate dueDate;

    private boolean gstInvoice = false;

    @NotBlank
    private String paymentMode; // CASH, CARD, UPI, CREDIT, SPLIT

    @NotNull
    @PositiveOrZero
    private BigDecimal paidAmount;

    @Size(max = 1000)
    private String notes;

    @NotEmpty
    @Valid
    private List<InvoiceItemRequest> items;
}
