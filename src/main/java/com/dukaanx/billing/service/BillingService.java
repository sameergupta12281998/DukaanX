package com.dukaanx.billing.service;

import com.dukaanx.billing.dto.*;
import com.dukaanx.common.response.PagedResponse;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface BillingService {

    // Invoice
    InvoiceResponse createInvoice(UUID shopId, InvoiceRequest request);

    InvoiceResponse getInvoice(UUID shopId, UUID invoiceId);

    PagedResponse<InvoiceSummaryResponse> getInvoices(UUID shopId, UUID customerId,
            String status, LocalDate startDate, LocalDate endDate,
            String keyword, Boolean gstInvoice, Pageable pageable);

    InvoiceResponse recordPayment(UUID shopId, UUID invoiceId, RecordInvoicePaymentRequest request);

    void deleteInvoice(UUID shopId, UUID invoiceId, String reason);

    InvoiceResponse restoreInvoice(UUID shopId, UUID invoiceId);

    void cancelInvoice(UUID shopId, UUID invoiceId);

    PagedResponse<InvoiceSummaryResponse> getDeletedInvoices(UUID shopId, Pageable pageable);

    List<InvoiceSummaryResponse> getRecentInvoices(UUID shopId);

    byte[] generateInvoicePdf(UUID shopId, UUID invoiceId);

    void sendInvoiceWhatsApp(UUID shopId, UUID invoiceId);

    // Estimate
    EstimateResponse createEstimate(UUID shopId, EstimateRequest request);

    EstimateResponse getEstimate(UUID shopId, UUID estimateId);

    PagedResponse<EstimateResponse> getEstimates(UUID shopId, UUID customerId,
            String status, LocalDate startDate, LocalDate endDate, Pageable pageable);

    EstimateResponse updateEstimate(UUID shopId, UUID estimateId, EstimateRequest request);

    InvoiceResponse convertEstimate(UUID shopId, UUID estimateId, ConvertEstimateRequest request);

    void deleteEstimate(UUID shopId, UUID estimateId);
}
