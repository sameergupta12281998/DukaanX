package com.dukaanx.purchase.service;

import com.dukaanx.common.response.PagedResponse;
import com.dukaanx.purchase.dto.*;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.UUID;

public interface PurchaseService {

    // Supplier
    PagedResponse<SupplierResponse> getSuppliers(UUID shopId, String keyword, Pageable pageable);

    SupplierResponse getSupplier(UUID shopId, UUID supplierId);

    SupplierResponse createSupplier(UUID shopId, SupplierRequest request);

    SupplierResponse updateSupplier(UUID shopId, UUID supplierId, SupplierRequest request);

    void deleteSupplier(UUID shopId, UUID supplierId);

    // Purchase
    PagedResponse<PurchaseSummaryResponse> getPurchases(UUID shopId, UUID supplierId,
            LocalDate startDate, LocalDate endDate, Pageable pageable);

    PurchaseResponse getPurchase(UUID shopId, UUID purchaseId);

    PurchaseResponse createPurchase(UUID shopId, PurchaseRequest request);

    void deletePurchase(UUID shopId, UUID purchaseId, String reason);

    // Purchase Return
    PurchaseReturnResponse createPurchaseReturn(UUID shopId, UUID purchaseId,
            PurchaseReturnRequest request);

    PurchaseReturnResponse getPurchaseReturn(UUID shopId, UUID returnId);

    PagedResponse<PurchaseReturnResponse> getPurchaseReturns(UUID shopId, Pageable pageable);
}
