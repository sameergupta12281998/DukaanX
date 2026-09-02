package com.dukaanx.shop.controller;

import com.dukaanx.common.constants.AppConstants;
import com.dukaanx.common.exception.BusinessException;
import com.dukaanx.common.response.ApiResponse;
import com.dukaanx.common.response.PagedResponse;
import com.dukaanx.security.UserPrincipal;
import com.dukaanx.shop.dto.ShopResponse;
import com.dukaanx.shop.dto.ShopSummaryResponse;
import com.dukaanx.shop.dto.UpdateInvoiceSettingsRequest;
import com.dukaanx.shop.dto.UpdateShopRequest;
import com.dukaanx.shop.service.ShopService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping(AppConstants.SHOP_API)
@RequiredArgsConstructor
@SecurityRequirement(name = "BearerAuth")
@Tag(name = "Shop", description = "Shop profile and settings management")
public class ShopController {

    private final ShopService shopService;

    @GetMapping("/me")
    @Operation(summary = "Get my shop details")
    @PreAuthorize("hasRole('SHOP_OWNER')")
    public ResponseEntity<ApiResponse<ShopResponse>> getMyShop(
            @AuthenticationPrincipal UserPrincipal principal) {
        ShopResponse response = shopService.getMyShop(principal.getShopId());
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PutMapping("/me")
    @Operation(summary = "Update shop details")
    @PreAuthorize("hasRole('SHOP_OWNER')")
    public ResponseEntity<ApiResponse<ShopResponse>> updateShop(
            @Valid @RequestBody UpdateShopRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        ShopResponse response = shopService.updateShop(principal.getShopId(), request);
        return ResponseEntity.ok(ApiResponse.success("Shop updated successfully", response));
    }

    @PutMapping("/me/invoice-settings")
    @Operation(summary = "Update invoice prefix settings")
    @PreAuthorize("hasRole('SHOP_OWNER')")
    public ResponseEntity<ApiResponse<ShopResponse>> updateInvoiceSettings(
            @Valid @RequestBody UpdateInvoiceSettingsRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        ShopResponse response = shopService.updateInvoiceSettings(principal.getShopId(), request);
        return ResponseEntity.ok(ApiResponse.success("Invoice settings updated", response));
    }

    @PutMapping("/me/loyalty-settings")
    @Operation(summary = "Enable/disable loyalty points and set the rupees-per-point rate")
    @PreAuthorize("hasRole('SHOP_OWNER')")
    public ResponseEntity<ApiResponse<ShopResponse>> updateLoyaltySettings(
            @Valid @RequestBody com.dukaanx.shop.dto.UpdateLoyaltySettingsRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        ShopResponse response = shopService.updateLoyaltySettings(principal.getShopId(), request);
        return ResponseEntity.ok(ApiResponse.success("Loyalty settings updated", response));
    }

    @PostMapping(value = "/me/logo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload shop logo (JPEG/PNG/WebP, max 2MB)")
    @PreAuthorize("hasRole('SHOP_OWNER')")
    public ResponseEntity<ApiResponse<String>> uploadLogo(
            @RequestParam MultipartFile file,
            @AuthenticationPrincipal UserPrincipal principal) {
        String logoUrl = shopService.uploadLogo(principal.getShopId(), file);
        return ResponseEntity.ok(ApiResponse.success("Logo uploaded successfully", logoUrl));
    }

    @DeleteMapping("/me/logo")
    @Operation(summary = "Delete shop logo")
    @PreAuthorize("hasRole('SHOP_OWNER')")
    public ResponseEntity<ApiResponse<Void>> deleteLogo(
            @AuthenticationPrincipal UserPrincipal principal) {
        shopService.deleteLogo(principal.getShopId());
        return ResponseEntity.ok(ApiResponse.success("Logo deleted successfully"));
    }

    // ── Admin endpoints ──────────────────────────────────────────

    @GetMapping
    @Operation(summary = "[Admin] List all shops with optional filters")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PagedResponse<ShopSummaryResponse>>> getAllShops(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        Sort sort = sortDir.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(size, AppConstants.MAX_PAGE_SIZE),
                sort);
        PagedResponse<ShopSummaryResponse> response =
                shopService.getAllShops(status, keyword, pageable);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/{shopId}")
    @Operation(summary = "[Admin] Get shop by ID")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ShopResponse>> getShopById(@PathVariable UUID shopId) {
        return ResponseEntity.ok(ApiResponse.success(shopService.getShopById(shopId)));
    }

    @PatchMapping("/{shopId}/status")
    @Operation(summary = "[Admin] Activate, block or suspend a shop")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> updateShopStatus(
            @PathVariable UUID shopId,
            @RequestParam String status) {
        validateStatus(status);
        shopService.updateShopStatus(shopId, status);
        return ResponseEntity.ok(ApiResponse.success("Shop status updated to: " + status));
    }

    private void validateStatus(String status) {
        if (!Set.of("ACTIVE", "BLOCKED", "SUSPENDED").contains(status)) {
            throw new BusinessException(
                    "Invalid status. Allowed: ACTIVE, BLOCKED, SUSPENDED", "INVALID_STATUS");
        }
    }
}
