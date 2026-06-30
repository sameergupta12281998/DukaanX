package com.dukaanx.purchase.controller;

import com.dukaanx.common.constants.AppConstants;
import com.dukaanx.common.response.ApiResponse;
import com.dukaanx.common.response.PagedResponse;
import com.dukaanx.purchase.dto.SupplierRequest;
import com.dukaanx.purchase.dto.SupplierResponse;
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

import java.util.UUID;

@RestController
@RequestMapping(AppConstants.PURCHASE_API + "/suppliers")
@RequiredArgsConstructor
@SecurityRequirement(name = "BearerAuth")
@PreAuthorize("hasRole('SHOP_OWNER')")
@Tag(name = "Purchase - Suppliers", description = "Supplier management")
public class SupplierController {

    private final PurchaseService purchaseService;

    @GetMapping
    @Operation(summary = "List all suppliers")
    public ResponseEntity<ApiResponse<PagedResponse<SupplierResponse>>> getSuppliers(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserPrincipal principal) {
        PagedResponse<SupplierResponse> response = purchaseService.getSuppliers(
                principal.getShopId(), keyword,
                PageRequest.of(page, Math.min(size, AppConstants.MAX_PAGE_SIZE),
                        Sort.by("name").ascending()));
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping
    @Operation(summary = "Add a new supplier")
    public ResponseEntity<ApiResponse<SupplierResponse>> createSupplier(
            @Valid @RequestBody SupplierRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        SupplierResponse response = purchaseService.createSupplier(principal.getShopId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Supplier added", response));
    }

    @GetMapping("/{supplierId}")
    @Operation(summary = "Get supplier details")
    public ResponseEntity<ApiResponse<SupplierResponse>> getSupplier(
            @PathVariable UUID supplierId,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success(
                purchaseService.getSupplier(principal.getShopId(), supplierId)));
    }

    @PutMapping("/{supplierId}")
    @Operation(summary = "Update a supplier")
    public ResponseEntity<ApiResponse<SupplierResponse>> updateSupplier(
            @PathVariable UUID supplierId,
            @Valid @RequestBody SupplierRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        SupplierResponse response = purchaseService.updateSupplier(
                principal.getShopId(), supplierId, request);
        return ResponseEntity.ok(ApiResponse.success("Supplier updated", response));
    }

    @DeleteMapping("/{supplierId}")
    @Operation(summary = "Delete a supplier")
    public ResponseEntity<ApiResponse<Void>> deleteSupplier(
            @PathVariable UUID supplierId,
            @AuthenticationPrincipal UserPrincipal principal) {
        purchaseService.deleteSupplier(principal.getShopId(), supplierId);
        return ResponseEntity.ok(ApiResponse.success("Supplier deleted"));
    }
}
