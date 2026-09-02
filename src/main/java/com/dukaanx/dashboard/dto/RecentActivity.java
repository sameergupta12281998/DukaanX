package com.dukaanx.dashboard.dto;

import com.dukaanx.billing.dto.InvoiceSummaryResponse;
import com.dukaanx.inventory.dto.ExpiringBatchResponse;
import com.dukaanx.inventory.dto.ProductResponse;
import lombok.*;

import java.util.List;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class RecentActivity {

    private List<InvoiceSummaryResponse> recentInvoices;
    private List<ProductResponse> lowStockProducts;
    private List<ExpiringBatchResponse> expiringBatches;
}
