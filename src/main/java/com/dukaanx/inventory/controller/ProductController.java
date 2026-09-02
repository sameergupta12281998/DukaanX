package com.dukaanx.inventory.controller;

import com.dukaanx.common.constants.AppConstants;
import com.dukaanx.common.response.ApiResponse;
import com.dukaanx.common.response.PagedResponse;
import com.dukaanx.inventory.dto.*;
import com.dukaanx.inventory.service.InventoryService;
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

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(AppConstants.INVENTORY_API + "/products")
@RequiredArgsConstructor
@SecurityRequirement(name = "BearerAuth")
@PreAuthorize("hasRole('SHOP_OWNER')")
@Tag(name = "Inventory - Products", description = "Product and stock management")
public class ProductController {

    private final InventoryService inventoryService;

    @GetMapping
    @Operation(summary = "List products with optional filters and search")
    public ResponseEntity<ApiResponse<PagedResponse<ProductResponse>>> getProducts(
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) UUID brandId,
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir,
            @AuthenticationPrincipal UserPrincipal principal) {
        Sort sort = sortDir.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        PagedResponse<ProductResponse> response = inventoryService.getProducts(
                principal.getShopId(), categoryId, brandId, active, keyword,
                PageRequest.of(page, Math.min(size, AppConstants.MAX_PAGE_SIZE), sort));
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/{productId}")
    @Operation(summary = "Get product by ID")
    public ResponseEntity<ApiResponse<ProductResponse>> getProduct(
            @PathVariable UUID productId,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success(
                inventoryService.getProduct(principal.getShopId(), productId)));
    }

    @GetMapping("/barcode/{barcode}")
    @Operation(summary = "Get product by barcode (used in barcode billing)")
    public ResponseEntity<ApiResponse<ProductResponse>> getProductByBarcode(
            @PathVariable String barcode,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success(
                inventoryService.getProductByBarcode(principal.getShopId(), barcode)));
    }

    @GetMapping("/low-stock")
    @Operation(summary = "Get all products with stock at or below low-stock alert level")
    public ResponseEntity<ApiResponse<List<ProductResponse>>> getLowStockProducts(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success(
                inventoryService.getLowStockProducts(principal.getShopId())));
    }

    @GetMapping("/expiring-batches")
    @Operation(summary = "Get purchased batches expiring within the given number of days (default 30)")
    public ResponseEntity<ApiResponse<List<ExpiringBatchResponse>>> getExpiringBatches(
            @RequestParam(defaultValue = "30") int days,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success(
                inventoryService.getExpiringBatches(principal.getShopId(), days)));
    }

    @PostMapping
    @Operation(summary = "Create a new product")
    public ResponseEntity<ApiResponse<ProductResponse>> createProduct(
            @Valid @RequestBody ProductRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        ProductResponse response = inventoryService.createProduct(principal.getShopId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Product created", response));
    }

    @PutMapping("/{productId}")
    @Operation(summary = "Update a product")
    public ResponseEntity<ApiResponse<ProductResponse>> updateProduct(
            @PathVariable UUID productId,
            @Valid @RequestBody ProductRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        ProductResponse response = inventoryService.updateProduct(
                principal.getShopId(), productId, request);
        return ResponseEntity.ok(ApiResponse.success("Product updated", response));
    }

    @DeleteMapping("/{productId}")
    @Operation(summary = "Soft-delete a product")
    public ResponseEntity<ApiResponse<Void>> deleteProduct(
            @PathVariable UUID productId,
            @AuthenticationPrincipal UserPrincipal principal) {
        inventoryService.deleteProduct(principal.getShopId(), productId);
        return ResponseEntity.ok(ApiResponse.success("Product deleted"));
    }

    @PostMapping(value = "/{productId}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload product image (JPEG/PNG/WebP, max 2MB)")
    public ResponseEntity<ApiResponse<String>> uploadImage(
            @PathVariable UUID productId,
            @RequestParam MultipartFile file,
            @AuthenticationPrincipal UserPrincipal principal) {
        String imageUrl = inventoryService.uploadProductImage(
                principal.getShopId(), productId, file);
        return ResponseEntity.ok(ApiResponse.success("Image uploaded", imageUrl));
    }

    @PostMapping("/{productId}/stock/adjust")
    @Operation(summary = "Manually adjust product stock (ADD / REMOVE / DAMAGE / RETURN / OPENING)")
    public ResponseEntity<ApiResponse<ProductResponse>> adjustStock(
            @PathVariable UUID productId,
            @Valid @RequestBody StockAdjustmentRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        ProductResponse response = inventoryService.adjustStock(
                principal.getShopId(), productId, request);
        return ResponseEntity.ok(ApiResponse.success("Stock adjusted", response));
    }

    @GetMapping("/{productId}/stock/history")
    @Operation(summary = "Get stock movement history for a product")
    public ResponseEntity<ApiResponse<PagedResponse<StockHistoryResponse>>> getStockHistory(
            @PathVariable UUID productId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserPrincipal principal) {
        PagedResponse<StockHistoryResponse> response = inventoryService.getStockHistory(
                principal.getShopId(), productId,
                PageRequest.of(page, Math.min(size, 100)));
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
