package com.dukaanx.admin.controller;

import com.dukaanx.admin.dto.AdminDashboardResponse;
import com.dukaanx.admin.dto.ShopAdminResponse;
import com.dukaanx.admin.dto.UpdateSubscriptionRequest;
import com.dukaanx.admin.service.AdminService;
import com.dukaanx.common.constants.AppConstants;
import com.dukaanx.common.response.ApiResponse;
import com.dukaanx.common.response.PagedResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping(AppConstants.ADMIN_API)
@RequiredArgsConstructor
@SecurityRequirement(name = "BearerAuth")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin", description = "Platform admin — shop management and subscription overrides")
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/dashboard")
    @Operation(summary = "Platform-wide dashboard: users, shops, subscriptions, revenue")
    public ResponseEntity<ApiResponse<AdminDashboardResponse>> getDashboard() {
        return ResponseEntity.ok(ApiResponse.success(adminService.getDashboard()));
    }

    @GetMapping("/shops")
    @Operation(summary = "List all shops with optional keyword search")
    public ResponseEntity<ApiResponse<PagedResponse<ShopAdminResponse>>> getAllShops(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PagedResponse<ShopAdminResponse> response = adminService.getAllShops(
                keyword,
                PageRequest.of(page, Math.min(size, AppConstants.MAX_PAGE_SIZE),
                        Sort.by("createdAt").descending()));
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/shops/{shopId}")
    @Operation(summary = "Get shop details including subscription status")
    public ResponseEntity<ApiResponse<ShopAdminResponse>> getShop(@PathVariable UUID shopId) {
        return ResponseEntity.ok(ApiResponse.success(adminService.getShop(shopId)));
    }

    @PutMapping("/shops/{shopId}/subscription")
    @Operation(summary = "Override a shop's subscription plan and end date")
    public ResponseEntity<ApiResponse<Void>> updateSubscription(
            @PathVariable UUID shopId,
            @Valid @RequestBody UpdateSubscriptionRequest request) {
        adminService.updateShopSubscription(shopId, request);
        return ResponseEntity.ok(ApiResponse.success("Subscription updated"));
    }

    @PostMapping("/shops/{shopId}/deactivate")
    @Operation(summary = "Suspend a shop (sets subscription status to SUSPENDED)")
    public ResponseEntity<ApiResponse<Void>> deactivateShop(
            @PathVariable UUID shopId,
            @RequestParam String reason) {
        adminService.deactivateShop(shopId, reason);
        return ResponseEntity.ok(ApiResponse.success("Shop deactivated"));
    }
}
