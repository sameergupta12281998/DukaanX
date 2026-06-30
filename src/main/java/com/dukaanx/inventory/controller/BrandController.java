package com.dukaanx.inventory.controller;

import com.dukaanx.common.constants.AppConstants;
import com.dukaanx.common.response.ApiResponse;
import com.dukaanx.inventory.dto.BrandRequest;
import com.dukaanx.inventory.dto.BrandResponse;
import com.dukaanx.inventory.service.InventoryService;
import com.dukaanx.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(AppConstants.INVENTORY_API + "/brands")
@RequiredArgsConstructor
@SecurityRequirement(name = "BearerAuth")
@PreAuthorize("hasRole('SHOP_OWNER')")
@Tag(name = "Inventory - Brands", description = "Product brand management")
public class BrandController {

    private final InventoryService inventoryService;

    @GetMapping
    @Operation(summary = "List all brands for the shop")
    public ResponseEntity<ApiResponse<List<BrandResponse>>> getBrands(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(
                ApiResponse.success(inventoryService.getBrands(principal.getShopId())));
    }

    @PostMapping
    @Operation(summary = "Create a new brand")
    public ResponseEntity<ApiResponse<BrandResponse>> createBrand(
            @Valid @RequestBody BrandRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        BrandResponse response = inventoryService.createBrand(principal.getShopId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Brand created", response));
    }

    @PutMapping("/{brandId}")
    @Operation(summary = "Update a brand")
    public ResponseEntity<ApiResponse<BrandResponse>> updateBrand(
            @PathVariable UUID brandId,
            @Valid @RequestBody BrandRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        BrandResponse response = inventoryService.updateBrand(
                principal.getShopId(), brandId, request);
        return ResponseEntity.ok(ApiResponse.success("Brand updated", response));
    }

    @DeleteMapping("/{brandId}")
    @Operation(summary = "Delete a brand")
    public ResponseEntity<ApiResponse<Void>> deleteBrand(
            @PathVariable UUID brandId,
            @AuthenticationPrincipal UserPrincipal principal) {
        inventoryService.deleteBrand(principal.getShopId(), brandId);
        return ResponseEntity.ok(ApiResponse.success("Brand deleted"));
    }
}
