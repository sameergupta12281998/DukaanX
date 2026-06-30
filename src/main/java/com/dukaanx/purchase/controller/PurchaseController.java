package com.dukaanx.purchase.controller;

import com.dukaanx.common.constants.AppConstants;
import com.dukaanx.common.response.ApiResponse;
import com.dukaanx.common.response.PagedResponse;
import com.dukaanx.purchase.dto.PurchaseRequest;
import com.dukaanx.purchase.dto.PurchaseResponse;
import com.dukaanx.purchase.dto.PurchaseSummaryResponse;
import com.dukaanx.purchase.service.PurchaseService;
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
@RequestMapping(AppConstants.PURCHASE_API)
@RequiredArgsConstructor
@SecurityRequirement(name = "BearerAuth")
@PreAuthorize("hasRole('SHOP_OWNER')")
@Tag(name = "Purchase", description = "Purchase entry management — auto-updates stock")
public class PurchaseController {

    private final PurchaseService purchaseService;

    @GetMapping
    @Operation(summary = "List purchase entries")
    public ResponseEntity<ApiResponse<PagedResponse<PurchaseSummaryResponse>>> getPurchases(
            @RequestParam(required = false) UUID supplierId,
            @RequestParam(required = false) LocalDate startDate,
            @RequestParam(required = false) LocalDate endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserPrincipal principal) {
        PagedResponse<PurchaseSummaryResponse> response = purchaseService.getPurchases(
                principal.getShopId(), supplierId, startDate, endDate,
                PageRequest.of(page, Math.min(size, AppConstants.MAX_PAGE_SIZE),
                        Sort.by("purchaseDate").descending()));
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping
    @Operation(summary = "Record a new purchase (stock increased automatically)")
    public ResponseEntity<ApiResponse<PurchaseResponse>> createPurchase(
            @Valid @RequestBody PurchaseRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        PurchaseResponse response = purchaseService.createPurchase(principal.getShopId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Purchase recorded", response));
    }

    @GetMapping("/{purchaseId}")
    @Operation(summary = "Get purchase with all line items")
    public ResponseEntity<ApiResponse<PurchaseResponse>> getPurchase(
            @PathVariable UUID purchaseId,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success(
                purchaseService.getPurchase(principal.getShopId(), purchaseId)));
    }

    @DeleteMapping("/{purchaseId}")
    @Operation(summary = "Delete a purchase (stock reversed)")
    public ResponseEntity<ApiResponse<Void>> deletePurchase(
            @PathVariable UUID purchaseId,
            @RequestParam String reason,
            @AuthenticationPrincipal UserPrincipal principal) {
        purchaseService.deletePurchase(principal.getShopId(), purchaseId, reason);
        return ResponseEntity.ok(ApiResponse.success("Purchase deleted and stock reversed"));
    }
}
