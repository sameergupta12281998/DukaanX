package com.dukaanx.shop.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateInvoiceSettingsRequest {

    @NotBlank(message = "Invoice prefix is required")
    @Size(min = 1, max = 20, message = "Invoice prefix must be between 1 and 20 characters")
    @Pattern(regexp = "^[A-Za-z0-9/-]+$", message = "Invoice prefix can only contain letters, numbers, / and -")
    private String invoicePrefix;
}
