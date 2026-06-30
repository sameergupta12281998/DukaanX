package com.dukaanx.expense.mapper;

import com.dukaanx.expense.dto.ExpenseCategoryRequest;
import com.dukaanx.expense.dto.ExpenseCategoryResponse;
import com.dukaanx.expense.dto.ExpenseResponse;
import com.dukaanx.expense.entity.Expense;
import com.dukaanx.expense.entity.ExpenseCategory;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface ExpenseMapper {

    ExpenseCategoryResponse toCategoryResponse(ExpenseCategory category);

    @Mapping(target = "categoryId", source = "category.id")
    @Mapping(target = "categoryName", source = "category.name")
    ExpenseResponse toExpenseResponse(Expense expense);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "shop", ignore = true)
    @Mapping(target = "active", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    void updateCategoryFromRequest(ExpenseCategoryRequest request,
                                   @MappingTarget ExpenseCategory category);
}
