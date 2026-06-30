package com.dukaanx.subscription.controller;

import com.dukaanx.common.constants.AppConstants;
import com.dukaanx.common.response.ApiResponse;
import com.dukaanx.security.UserPrincipal;
import com.dukaanx.subscription.dto.RenewSubscriptionRequest;
import com.dukaanx.subscription.dto.SubscriptionPlanResponse;
import com.dukaanx.subscription.dto.SubscriptionResponse;
import com.dukaanx.subscription.service.SubscriptionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(AppConstants.SUBSCRIPTION_API)
@RequiredArgsConstructor
@SecurityRequirement(name = "BearerAuth")
@Tag(name = "Subscription", description = "Subscription plan and renewal management")
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    @GetMapping("/plans")
    @Operation(summary = "Get all available subscription plans")
    public ResponseEntity<ApiResponse<List<SubscriptionPlanResponse>>> getPlans() {
        return ResponseEntity.ok(ApiResponse.success(subscriptionService.getAllPlans()));
    }

    @GetMapping("/me")
    @Operation(summary = "Get my current subscription details")
    @PreAuthorize("hasRole('SHOP_OWNER')")
    public ResponseEntity<ApiResponse<SubscriptionResponse>> getMySubscription(
            @AuthenticationPrincipal UserPrincipal principal) {
        SubscriptionResponse response = subscriptionService.getMySubscription(principal.getShopId());
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping("/renew")
    @Operation(summary = "Initiate subscription renewal (returns plan details for payment)")
    @PreAuthorize("hasRole('SHOP_OWNER')")
    public ResponseEntity<ApiResponse<SubscriptionResponse>> initiateRenewal(
            @Valid @RequestBody RenewSubscriptionRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        SubscriptionResponse response =
                subscriptionService.initiateRenewal(principal.getShopId(), request);
        return ResponseEntity.ok(ApiResponse.success(
                "Renewal initiated. Proceed to payment.", response));
    }

    @GetMapping("/{shopId}")
    @Operation(summary = "[Admin] Get subscription for any shop")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<SubscriptionResponse>> getSubscriptionByShopId(
            @PathVariable UUID shopId) {
        return ResponseEntity.ok(
                ApiResponse.success(subscriptionService.getSubscriptionByShopId(shopId)));
    }
}
