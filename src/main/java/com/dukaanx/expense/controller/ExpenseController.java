package com.dukaanx.expense.controller;

import com.dukaanx.common.constants.AppConstants;
import com.dukaanx.common.response.ApiResponse;
import com.dukaanx.common.response.PagedResponse;
import com.dukaanx.expense.dto.*;
import com.dukaanx.expense.service.ExpenseService;
import com.dukaanx.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(AppConstants.EXPENSE_API)
@RequiredArgsConstructor
@SecurityRequirement(name = "BearerAuth")
@PreAuthorize("hasRole('SHOP_OWNER')")
@Tag(name = "Expense", description = "Expense tracking and category management")
public class ExpenseController {

    private final ExpenseService expenseService;

    // ── Categories ───────────────────────────────────────────────

    @GetMapping("/categories")
    @Operation(summary = "List all expense categories")
    public ResponseEntity<ApiResponse<List<ExpenseCategoryResponse>>> getCategories(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success(
                expenseService.getCategories(principal.getShopId())));
    }

    @PostMapping("/categories")
    @Operation(summary = "Create an expense category")
    public ResponseEntity<ApiResponse<ExpenseCategoryResponse>> createCategory(
            @Valid @RequestBody ExpenseCategoryRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        ExpenseCategoryResponse response = expenseService.createCategory(
                principal.getShopId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Category created", response));
    }

    @PutMapping("/categories/{categoryId}")
    @Operation(summary = "Update an expense category")
    public ResponseEntity<ApiResponse<ExpenseCategoryResponse>> updateCategory(
            @PathVariable UUID categoryId,
            @Valid @RequestBody ExpenseCategoryRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        ExpenseCategoryResponse response = expenseService.updateCategory(
                principal.getShopId(), categoryId, request);
        return ResponseEntity.ok(ApiResponse.success("Category updated", response));
    }

    @DeleteMapping("/categories/{categoryId}")
    @Operation(summary = "Delete an expense category")
    public ResponseEntity<ApiResponse<Void>> deleteCategory(
            @PathVariable UUID categoryId,
            @AuthenticationPrincipal UserPrincipal principal) {
        expenseService.deleteCategory(principal.getShopId(), categoryId);
        return ResponseEntity.ok(ApiResponse.success("Category deleted"));
    }

    // ── Expenses ─────────────────────────────────────────────────

    @GetMapping
    @Operation(summary = "List expenses with optional filters")
    public ResponseEntity<ApiResponse<PagedResponse<ExpenseResponse>>> getExpenses(
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) LocalDate startDate,
            @RequestParam(required = false) LocalDate endDate,
            @RequestParam(required = false) String paymentMode,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "expenseDate") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            @AuthenticationPrincipal UserPrincipal principal) {
        Sort sort = sortDir.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        PagedResponse<ExpenseResponse> response = expenseService.getExpenses(
                principal.getShopId(), categoryId, startDate, endDate, paymentMode,
                PageRequest.of(page, Math.min(size, AppConstants.MAX_PAGE_SIZE), sort));
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping
    @Operation(summary = "Add a new expense")
    public ResponseEntity<ApiResponse<ExpenseResponse>> createExpense(
            @Valid @RequestBody ExpenseRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        ExpenseResponse response = expenseService.createExpense(principal.getShopId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Expense recorded", response));
    }

    @GetMapping("/{expenseId}")
    @Operation(summary = "Get a single expense")
    public ResponseEntity<ApiResponse<ExpenseResponse>> getExpense(
            @PathVariable UUID expenseId,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success(
                expenseService.getExpense(principal.getShopId(), expenseId)));
    }

    @PutMapping("/{expenseId}")
    @Operation(summary = "Update an expense")
    public ResponseEntity<ApiResponse<ExpenseResponse>> updateExpense(
            @PathVariable UUID expenseId,
            @Valid @RequestBody ExpenseRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        ExpenseResponse response = expenseService.updateExpense(
                principal.getShopId(), expenseId, request);
        return ResponseEntity.ok(ApiResponse.success("Expense updated", response));
    }

    @DeleteMapping("/{expenseId}")
    @Operation(summary = "Delete an expense")
    public ResponseEntity<ApiResponse<Void>> deleteExpense(
            @PathVariable UUID expenseId,
            @AuthenticationPrincipal UserPrincipal principal) {
        expenseService.deleteExpense(principal.getShopId(), expenseId);
        return ResponseEntity.ok(ApiResponse.success("Expense deleted"));
    }

    @PostMapping(value = "/{expenseId}/receipt", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload receipt image for an expense")
    public ResponseEntity<ApiResponse<String>> uploadReceipt(
            @PathVariable UUID expenseId,
            @RequestParam MultipartFile file,
            @AuthenticationPrincipal UserPrincipal principal) {
        String url = expenseService.uploadReceipt(principal.getShopId(), expenseId, file);
        return ResponseEntity.ok(ApiResponse.success("Receipt uploaded", url));
    }
}
