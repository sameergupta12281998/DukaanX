package com.dukaanx.inventory.service;

import com.dukaanx.common.response.PagedResponse;
import com.dukaanx.inventory.dto.*;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface InventoryService {

    // ── Categories ──────────────────────────────────────────────
    List<CategoryResponse> getCategories(UUID shopId);
    CategoryResponse createCategory(UUID shopId, CategoryRequest request);
    CategoryResponse updateCategory(UUID shopId, UUID categoryId, CategoryRequest request);
    void deleteCategory(UUID shopId, UUID categoryId);

    // ── Brands ──────────────────────────────────────────────────
    List<BrandResponse> getBrands(UUID shopId);
    BrandResponse createBrand(UUID shopId, BrandRequest request);
    BrandResponse updateBrand(UUID shopId, UUID brandId, BrandRequest request);
    void deleteBrand(UUID shopId, UUID brandId);

    // ── Products ─────────────────────────────────────────────────
    PagedResponse<ProductResponse> getProducts(UUID shopId, UUID categoryId, UUID brandId,
                                               Boolean active, String keyword, Pageable pageable);
    ProductResponse getProduct(UUID shopId, UUID productId);
    ProductResponse getProductByBarcode(UUID shopId, String barcode);
    ProductResponse createProduct(UUID shopId, ProductRequest request);
    ProductResponse updateProduct(UUID shopId, UUID productId, ProductRequest request);
    void deleteProduct(UUID shopId, UUID productId);
    String uploadProductImage(UUID shopId, UUID productId, MultipartFile file);

    // ── Stock ────────────────────────────────────────────────────
    ProductResponse adjustStock(UUID shopId, UUID productId, StockAdjustmentRequest request);
    PagedResponse<StockHistoryResponse> getStockHistory(UUID shopId, UUID productId, Pageable pageable);
    List<ProductResponse> getLowStockProducts(UUID shopId);
    List<ExpiringBatchResponse> getExpiringBatches(UUID shopId, int daysAhead);

    // ── Internal (called by Billing/Purchase modules) ─────────────
    void reduceStock(UUID shopId, UUID productId, BigDecimal quantity,
                     String referenceType, UUID referenceId);
    void restoreStock(UUID shopId, UUID productId, BigDecimal quantity,
                      String referenceType, UUID referenceId);
    void addStock(UUID shopId, UUID productId, BigDecimal quantity,
                  String referenceType, UUID referenceId);
}
