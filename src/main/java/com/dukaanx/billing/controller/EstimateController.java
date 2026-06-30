package com.dukaanx.billing.controller;

import com.dukaanx.billing.dto.*;
import com.dukaanx.billing.service.BillingService;
import com.dukaanx.common.constants.AppConstants;
import com.dukaanx.common.response.ApiResponse;
import com.dukaanx.common.response.PagedResponse;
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

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping(AppConstants.BILLING_API + "/estimates")
@RequiredArgsConstructor
@SecurityRequirement(name = "BearerAuth")
@PreAuthorize("hasRole('SHOP_OWNER')")
@Tag(name = "Billing - Estimates", description = "Estimate / quotation management")
public class EstimateController {

    private final BillingService billingService;

    @GetMapping
    @Operation(summary = "List estimates with filters")
    public ResponseEntity<ApiResponse<PagedResponse<EstimateResponse>>> getEstimates(
            @RequestParam(required = false) UUID customerId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) LocalDate startDate,
            @RequestParam(required = false) LocalDate endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "estimateDate") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            @AuthenticationPrincipal UserPrincipal principal) {
        Sort sort = sortDir.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        PagedResponse<EstimateResponse> response = billingService.getEstimates(
                principal.getShopId(), customerId, status, startDate, endDate,
                PageRequest.of(page, Math.min(size, AppConstants.MAX_PAGE_SIZE), sort));
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping
    @Operation(summary = "Create a new estimate / quotation")
    public ResponseEntity<ApiResponse<EstimateResponse>> createEstimate(
            @Valid @RequestBody EstimateRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        EstimateResponse response = billingService.createEstimate(principal.getShopId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Estimate created", response));
    }

    @GetMapping("/{estimateId}")
    @Operation(summary = "Get estimate with full line items")
    public ResponseEntity<ApiResponse<EstimateResponse>> getEstimate(
            @PathVariable UUID estimateId,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success(
                billingService.getEstimate(principal.getShopId(), estimateId)));
    }

    @PutMapping("/{estimateId}")
    @Operation(summary = "Update an estimate (only while DRAFT or SENT)")
    public ResponseEntity<ApiResponse<EstimateResponse>> updateEstimate(
            @PathVariable UUID estimateId,
            @Valid @RequestBody EstimateRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        EstimateResponse response = billingService.updateEstimate(
                principal.getShopId(), estimateId, request);
        return ResponseEntity.ok(ApiResponse.success("Estimate updated", response));
    }

    @PostMapping("/{estimateId}/convert")
    @Operation(summary = "Convert estimate to an invoice")
    public ResponseEntity<ApiResponse<InvoiceResponse>> convertEstimate(
            @PathVariable UUID estimateId,
            @Valid @RequestBody ConvertEstimateRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        InvoiceResponse response = billingService.convertEstimate(
                principal.getShopId(), estimateId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Estimate converted to invoice", response));
    }

    @DeleteMapping("/{estimateId}")
    @Operation(summary = "Delete an estimate")
    public ResponseEntity<ApiResponse<Void>> deleteEstimate(
            @PathVariable UUID estimateId,
            @AuthenticationPrincipal UserPrincipal principal) {
        billingService.deleteEstimate(principal.getShopId(), estimateId);
        return ResponseEntity.ok(ApiResponse.success("Estimate deleted"));
    }
}
