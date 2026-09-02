package com.dukaanx.customer.controller;

import com.dukaanx.common.constants.AppConstants;
import com.dukaanx.common.response.ApiResponse;
import com.dukaanx.common.response.PagedResponse;
import com.dukaanx.customer.dto.*;
import com.dukaanx.customer.service.CustomerService;
import com.dukaanx.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping(AppConstants.CUSTOMER_API)
@RequiredArgsConstructor
@SecurityRequirement(name = "BearerAuth")
@PreAuthorize("hasRole('SHOP_OWNER')")
@Tag(name = "Customer", description = "Customer management and ledger")
public class CustomerController {

    private final CustomerService customerService;

    @GetMapping
    @Operation(summary = "List customers with optional search and filters")
    public ResponseEntity<ApiResponse<PagedResponse<CustomerSummaryResponse>>> getCustomers(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Boolean hasOutstanding,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir,
            @AuthenticationPrincipal UserPrincipal principal) {
        Sort sort = sortDir.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        PagedResponse<CustomerSummaryResponse> response = customerService.getCustomers(
                principal.getShopId(), keyword, hasOutstanding,
                PageRequest.of(page, Math.min(size, AppConstants.MAX_PAGE_SIZE), sort));
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/lookup")
    @Operation(summary = "Look up a customer by exact mobile number — used to auto-fill known customers while billing")
    public ResponseEntity<ApiResponse<CustomerResponse>> lookupByMobile(
            @RequestParam String mobile,
            @AuthenticationPrincipal UserPrincipal principal) {
        CustomerResponse response = customerService.getCustomerByMobile(principal.getShopId(), mobile);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/outstanding")
    @Operation(summary = "List customers with outstanding balance")
    public ResponseEntity<ApiResponse<PagedResponse<CustomerSummaryResponse>>> getOutstanding(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserPrincipal principal) {
        PagedResponse<CustomerSummaryResponse> response = customerService.getOutstandingCustomers(
                principal.getShopId(),
                PageRequest.of(page, Math.min(size, AppConstants.MAX_PAGE_SIZE),
                        Sort.by("outstandingBalance").descending()));
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping
    @Operation(summary = "Add a new customer")
    public ResponseEntity<ApiResponse<CustomerResponse>> createCustomer(
            @Valid @RequestBody CustomerRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        CustomerResponse response = customerService.createCustomer(principal.getShopId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Customer added successfully", response));
    }

    @GetMapping("/{customerId}")
    @Operation(summary = "Get customer details")
    public ResponseEntity<ApiResponse<CustomerResponse>> getCustomer(
            @PathVariable UUID customerId,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success(
                customerService.getCustomer(principal.getShopId(), customerId)));
    }

    @PutMapping("/{customerId}")
    @Operation(summary = "Update customer details")
    public ResponseEntity<ApiResponse<CustomerResponse>> updateCustomer(
            @PathVariable UUID customerId,
            @Valid @RequestBody CustomerRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        CustomerResponse response = customerService.updateCustomer(
                principal.getShopId(), customerId, request);
        return ResponseEntity.ok(ApiResponse.success("Customer updated", response));
    }

    @DeleteMapping("/{customerId}")
    @Operation(summary = "Delete a customer (only if no outstanding balance)")
    public ResponseEntity<ApiResponse<Void>> deleteCustomer(
            @PathVariable UUID customerId,
            @AuthenticationPrincipal UserPrincipal principal) {
        customerService.deleteCustomer(principal.getShopId(), customerId);
        return ResponseEntity.ok(ApiResponse.success("Customer deleted"));
    }

    @GetMapping("/{customerId}/ledger")
    @Operation(summary = "Get customer transaction ledger")
    public ResponseEntity<ApiResponse<PagedResponse<LedgerEntryResponse>>> getLedger(
            @PathVariable UUID customerId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserPrincipal principal) {
        PagedResponse<LedgerEntryResponse> response = customerService.getLedger(
                principal.getShopId(), customerId,
                PageRequest.of(page, Math.min(size, AppConstants.MAX_PAGE_SIZE)));
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping("/{customerId}/payment")
    @Operation(summary = "Record a payment from the customer (reduces outstanding balance)")
    public ResponseEntity<ApiResponse<CustomerResponse>> recordPayment(
            @PathVariable UUID customerId,
            @Valid @RequestBody RecordPaymentRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        CustomerResponse response = customerService.recordPayment(
                principal.getShopId(), customerId, request);
        return ResponseEntity.ok(ApiResponse.success("Payment recorded successfully", response));
    }
}
