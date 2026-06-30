package com.dukaanx.expense.service;

import com.dukaanx.common.response.PagedResponse;
import com.dukaanx.expense.dto.*;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface ExpenseService {

    List<ExpenseCategoryResponse> getCategories(UUID shopId);

    ExpenseCategoryResponse createCategory(UUID shopId, ExpenseCategoryRequest request);

    ExpenseCategoryResponse updateCategory(UUID shopId, UUID categoryId,
                                           ExpenseCategoryRequest request);

    void deleteCategory(UUID shopId, UUID categoryId);

    PagedResponse<ExpenseResponse> getExpenses(UUID shopId, UUID categoryId,
            LocalDate startDate, LocalDate endDate, String paymentMode, Pageable pageable);

    ExpenseResponse getExpense(UUID shopId, UUID expenseId);

    ExpenseResponse createExpense(UUID shopId, ExpenseRequest request);

    ExpenseResponse updateExpense(UUID shopId, UUID expenseId, ExpenseRequest request);

    void deleteExpense(UUID shopId, UUID expenseId);

    String uploadReceipt(UUID shopId, UUID expenseId, MultipartFile file);
}
