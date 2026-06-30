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
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(AppConstants.BILLING_API + "/invoices")
@RequiredArgsConstructor
@SecurityRequirement(name = "BearerAuth")
@PreAuthorize("hasRole('SHOP_OWNER')")
@Tag(name = "Billing - Invoices", description = "Invoice creation, management and PDF")
public class InvoiceController {

    private final BillingService billingService;

    @GetMapping
    @Operation(summary = "List invoices with filters")
    public ResponseEntity<ApiResponse<PagedResponse<InvoiceSummaryResponse>>> getInvoices(
            @RequestParam(required = false) UUID customerId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) LocalDate startDate,
            @RequestParam(required = false) LocalDate endDate,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Boolean gstInvoice,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "invoiceDate") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            @AuthenticationPrincipal UserPrincipal principal) {
        Sort sort = sortDir.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        PagedResponse<InvoiceSummaryResponse> response = billingService.getInvoices(
                principal.getShopId(), customerId, status, startDate, endDate,
                keyword, gstInvoice,
                PageRequest.of(page, Math.min(size, AppConstants.MAX_PAGE_SIZE), sort));
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping
    @Operation(summary = "Create a new invoice / bill")
    public ResponseEntity<ApiResponse<InvoiceResponse>> createInvoice(
            @Valid @RequestBody InvoiceRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        InvoiceResponse response = billingService.createInvoice(principal.getShopId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Invoice created", response));
    }

    @GetMapping("/{invoiceId}")
    @Operation(summary = "Get invoice with full line items")
    public ResponseEntity<ApiResponse<InvoiceResponse>> getInvoice(
            @PathVariable UUID invoiceId,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success(
                billingService.getInvoice(principal.getShopId(), invoiceId)));
    }

    @PatchMapping("/{invoiceId}/payment")
    @Operation(summary = "Record additional payment on a partially-paid invoice")
    public ResponseEntity<ApiResponse<InvoiceResponse>> recordPayment(
            @PathVariable UUID invoiceId,
            @Valid @RequestBody RecordInvoicePaymentRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        InvoiceResponse response = billingService.recordPayment(
                principal.getShopId(), invoiceId, request);
        return ResponseEntity.ok(ApiResponse.success("Payment recorded", response));
    }

    @DeleteMapping("/{invoiceId}")
    @Operation(summary = "Soft-delete invoice (stock restored, customer balance adjusted)")
    public ResponseEntity<ApiResponse<Void>> deleteInvoice(
            @PathVariable UUID invoiceId,
            @RequestParam String reason,
            @AuthenticationPrincipal UserPrincipal principal) {
        billingService.deleteInvoice(principal.getShopId(), invoiceId, reason);
        return ResponseEntity.ok(ApiResponse.success("Invoice deleted"));
    }

    @PatchMapping("/{invoiceId}/restore")
    @Operation(summary = "Restore a soft-deleted invoice")
    public ResponseEntity<ApiResponse<InvoiceResponse>> restoreInvoice(
            @PathVariable UUID invoiceId,
            @AuthenticationPrincipal UserPrincipal principal) {
        InvoiceResponse response = billingService.restoreInvoice(principal.getShopId(), invoiceId);
        return ResponseEntity.ok(ApiResponse.success("Invoice restored", response));
    }

    @PatchMapping("/{invoiceId}/cancel")
    @Operation(summary = "Cancel an issued invoice (stock restored)")
    public ResponseEntity<ApiResponse<Void>> cancelInvoice(
            @PathVariable UUID invoiceId,
            @AuthenticationPrincipal UserPrincipal principal) {
        billingService.cancelInvoice(principal.getShopId(), invoiceId);
        return ResponseEntity.ok(ApiResponse.success("Invoice cancelled"));
    }

    @GetMapping("/deleted")
    @Operation(summary = "List soft-deleted invoices")
    public ResponseEntity<ApiResponse<PagedResponse<InvoiceSummaryResponse>>> getDeletedInvoices(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserPrincipal principal) {
        PagedResponse<InvoiceSummaryResponse> response = billingService.getDeletedInvoices(
                principal.getShopId(),
                PageRequest.of(page, Math.min(size, AppConstants.MAX_PAGE_SIZE)));
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/recent")
    @Operation(summary = "Get 5 most recent invoices (for dashboard)")
    public ResponseEntity<ApiResponse<List<InvoiceSummaryResponse>>> getRecentInvoices(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success(
                billingService.getRecentInvoices(principal.getShopId())));
    }

    @GetMapping("/{invoiceId}/pdf")
    @Operation(summary = "Download invoice as PDF")
    public ResponseEntity<byte[]> downloadPdf(
            @PathVariable UUID invoiceId,
            @AuthenticationPrincipal UserPrincipal principal) {
        byte[] pdf = billingService.generateInvoicePdf(principal.getShopId(), invoiceId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"invoice-" + invoiceId + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @PostMapping("/{invoiceId}/whatsapp")
    @Operation(summary = "Send invoice via WhatsApp to customer")
    public ResponseEntity<ApiResponse<Void>> sendWhatsApp(
            @PathVariable UUID invoiceId,
            @AuthenticationPrincipal UserPrincipal principal) {
        billingService.sendInvoiceWhatsApp(principal.getShopId(), invoiceId);
        return ResponseEntity.ok(ApiResponse.success("Invoice sent via WhatsApp"));
    }
}
