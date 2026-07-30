package com.dukaanx.purchase.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
public class PurchaseReturnRequest {

    @NotNull
    private LocalDate returnDate;

    @Size(max = 500)
    private String reason;

    @NotEmpty
    @Valid
    private List<PurchaseReturnItemRequest> items;
}
