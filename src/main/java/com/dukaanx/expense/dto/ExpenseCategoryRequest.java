package com.dukaanx.expense.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class ExpenseCategoryRequest {

    @NotBlank
    @Size(min = 2, max = 100)
    private String name;

    @Size(max = 10)
    private String icon;
}
