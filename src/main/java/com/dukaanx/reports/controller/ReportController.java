package com.dukaanx.reports.controller;

import com.dukaanx.common.constants.AppConstants;
import com.dukaanx.common.response.ApiResponse;
import com.dukaanx.reports.dto.*;
import com.dukaanx.reports.service.ReportService;
import com.dukaanx.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping(AppConstants.REPORTS_API)
@RequiredArgsConstructor
@SecurityRequirement(name = "BearerAuth")
@PreAuthorize("hasRole('SHOP_OWNER')")
@Tag(name = "Reports", description = "Aggregated reports for sales, purchases, expenses, P&L, and stock")
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/sales")
    @Operation(summary = "Sales summary report for a date range")
    public ResponseEntity<ApiResponse<SalesSummaryReport>> getSalesReport(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success(
                reportService.getSalesReport(principal.getShopId(), startDate, endDate)));
    }

    @GetMapping("/purchases")
    @Operation(summary = "Purchase summary report for a date range")
    public ResponseEntity<ApiResponse<PurchaseSummaryReport>> getPurchaseReport(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success(
                reportService.getPurchaseReport(principal.getShopId(), startDate, endDate)));
    }

    @GetMapping("/expenses")
    @Operation(summary = "Expense summary report with category breakdown")
    public ResponseEntity<ApiResponse<ExpenseSummaryReport>> getExpenseReport(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success(
                reportService.getExpenseReport(principal.getShopId(), startDate, endDate)));
    }

    @GetMapping("/profit-loss")
    @Operation(summary = "Profit & Loss statement for a date range")
    public ResponseEntity<ApiResponse<ProfitLossReport>> getProfitLossReport(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success(
                reportService.getProfitLossReport(principal.getShopId(), startDate, endDate)));
    }

    @GetMapping("/stock")
    @Operation(summary = "Current stock levels, low-stock items, and inventory value")
    public ResponseEntity<ApiResponse<StockReport>> getStockReport(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success(
                reportService.getStockReport(principal.getShopId())));
    }

    @GetMapping("/gst")
    @Operation(summary = "GST report: CGST/SGST/IGST collected, GST vs non-GST invoice split, net payable")
    public ResponseEntity<ApiResponse<GstReport>> getGstReport(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success(
                reportService.getGstReport(principal.getShopId(), startDate, endDate)));
    }

    @GetMapping("/deleted-bills")
    @Operation(summary = "Deleted invoices report for a date range")
    public ResponseEntity<ApiResponse<DeletedBillsReport>> getDeletedBillsReport(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success(
                reportService.getDeletedBillsReport(principal.getShopId(), startDate, endDate)));
    }
}
