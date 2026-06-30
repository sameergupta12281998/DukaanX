package com.dukaanx.reports.dto;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class StockReport {

    private long totalProducts;
    private long lowStockCount;
    private long outOfStockCount;
    private BigDecimal totalStockValue;
    private List<StockEntry> lowStockItems;

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class StockEntry {
        private String productName;
        private String sku;
        private BigDecimal currentStock;
        private BigDecimal lowStockAlert;
        private BigDecimal sellingPrice;
    }
}
