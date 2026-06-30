package com.dukaanx.dashboard.controller;

import com.dukaanx.common.constants.AppConstants;
import com.dukaanx.common.response.ApiResponse;
import com.dukaanx.dashboard.dto.DashboardResponse;
import com.dukaanx.dashboard.service.DashboardService;
import com.dukaanx.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(AppConstants.DASHBOARD_API)
@RequiredArgsConstructor
@SecurityRequirement(name = "BearerAuth")
@PreAuthorize("hasRole('SHOP_OWNER')")
@Tag(name = "Dashboard", description = "Shop owner dashboard — today and month summary")
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping
    @Operation(summary = "Get full dashboard: today, current month, outstandings, recent activity")
    public ResponseEntity<ApiResponse<DashboardResponse>> getDashboard(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success(
                dashboardService.getDashboard(principal.getShopId())));
    }
}
