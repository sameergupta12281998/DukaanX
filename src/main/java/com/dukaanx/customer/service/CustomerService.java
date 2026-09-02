package com.dukaanx.customer.service;

import com.dukaanx.common.response.PagedResponse;
import com.dukaanx.customer.dto.*;
import com.dukaanx.customer.entity.CustomerLedger;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public interface CustomerService {

    CustomerResponse createCustomer(UUID shopId, CustomerRequest request);

    CustomerResponse updateCustomer(UUID shopId, UUID customerId, CustomerRequest request);

    CustomerResponse getCustomer(UUID shopId, UUID customerId);

    PagedResponse<CustomerSummaryResponse> getCustomers(
            UUID shopId, String keyword, Boolean hasOutstanding, Pageable pageable);

    PagedResponse<CustomerSummaryResponse> getOutstandingCustomers(UUID shopId, Pageable pageable);

    void deleteCustomer(UUID shopId, UUID customerId);

    CustomerResponse recordPayment(UUID shopId, UUID customerId, RecordPaymentRequest request);

    CustomerResponse getCustomerByMobile(UUID shopId, String mobile);

    PagedResponse<LedgerEntryResponse> getLedger(UUID shopId, UUID customerId, Pageable pageable);

    // Internal methods called by BillingService
    void recordSale(UUID shopId, UUID customerId, BigDecimal amount,
                    String invoiceNumber, UUID invoiceId, LocalDate date);

    void recordReturn(UUID shopId, UUID customerId, BigDecimal amount,
                      String invoiceNumber, UUID invoiceId, LocalDate date);

    CustomerLedger addLedgerEntry(UUID shopId, UUID customerId, String transactionType,
                                  BigDecimal amount, BigDecimal newBalance,
                                  String description, String referenceType,
                                  UUID referenceId, String paymentMode, LocalDate date);

    void awardPoints(UUID shopId, UUID customerId, BigDecimal amountPaid);
}
