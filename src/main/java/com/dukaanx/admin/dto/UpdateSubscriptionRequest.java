package com.dukaanx.admin.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.time.LocalDate;
import java.util.UUID;

@Data
public class UpdateSubscriptionRequest {

    @NotNull
    private UUID planId;

    @NotNull @FutureOrPresent
    private LocalDate newEndDate;

    @NotBlank
    private String reason;
}
