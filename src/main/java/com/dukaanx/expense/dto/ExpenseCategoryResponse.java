package com.dukaanx.expense.dto;

import lombok.*;

import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class ExpenseCategoryResponse {

    private UUID id;
    private String name;
    private String icon;
    private boolean active;
}
