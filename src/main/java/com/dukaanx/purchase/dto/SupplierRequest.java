package com.dukaanx.purchase.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class SupplierRequest {

    @NotBlank
    @Size(min = 2, max = 150)
    private String name;

    @Size(max = 100)
    private String contactPerson;

    @Pattern(regexp = "^[6-9]\\d{9}$", message = "Invalid Indian mobile number")
    private String mobile;

    @Email @Size(max = 150)
    private String email;

    @Size(max = 500)
    private String address;

    @Pattern(regexp = "^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][1-9A-Z]Z[0-9A-Z]$",
            message = "Invalid GST number format")
    private String gstNumber;
}
