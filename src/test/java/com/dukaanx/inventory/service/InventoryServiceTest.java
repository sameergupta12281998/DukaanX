package com.dukaanx.inventory.service;

import com.dukaanx.audit.service.AuditService;
import com.dukaanx.common.exception.BusinessException;
import com.dukaanx.common.exception.DuplicateResourceException;
import com.dukaanx.common.exception.ResourceNotFoundException;
import com.dukaanx.inventory.dto.CategoryRequest;
import com.dukaanx.inventory.dto.ProductRequest;
import com.dukaanx.inventory.dto.ProductResponse;
import com.dukaanx.inventory.dto.StockAdjustmentRequest;
import com.dukaanx.inventory.entity.Category;
import com.dukaanx.inventory.entity.Product;
import com.dukaanx.inventory.mapper.InventoryMapper;
import com.dukaanx.inventory.repository.*;
import com.dukaanx.inventory.serviceimpl.InventoryServiceImpl;
import com.dukaanx.shop.entity.Shop;
import com.dukaanx.shop.repository.ShopRepository;
import com.dukaanx.subscription.validator.SubscriptionGuard;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("InventoryService Unit Tests")
class InventoryServiceTest {

    @Mock private CategoryRepository categoryRepository;
    @Mock private BrandRepository brandRepository;
    @Mock private ProductRepository productRepository;
    @Mock private StockHistoryRepository stockHistoryRepository;
    @Mock private ShopRepository shopRepository;
    @Mock private InventoryMapper inventoryMapper;
    @Mock private AuditService auditService;
    @Mock private SubscriptionGuard subscriptionGuard;

    @InjectMocks private InventoryServiceImpl inventoryService;

    private Shop buildShop(UUID shopId) {
        return Shop.builder().id(shopId).build();
    }

    private Product buildProduct(UUID shopId, BigDecimal stock) {
        Shop shop = buildShop(shopId);
        return Product.builder()
                .id(UUID.randomUUID()).shop(shop)
                .name("Test Product").unit("PCS")
                .purchasePrice(BigDecimal.TEN).sellingPrice(BigDecimal.valueOf(15))
                .gstPercentage(BigDecimal.ZERO)
                .stock(stock).lowStockAlert(BigDecimal.valueOf(5))
                .active(true).build();
    }

    // ── Category tests ───────────────────────────────────────────

    @Test
    @DisplayName("createCategory - throws on duplicate name within shop")
    void createCategory_duplicateName_throws() {
        UUID shopId = UUID.randomUUID();
        CategoryRequest request = new CategoryRequest();
        request.setName("Electronics");

        doNothing().when(subscriptionGuard).requireActive(shopId);
        when(categoryRepository.existsByShopIdAndNameIgnoreCaseAndDeletedFalse(shopId, "Electronics"))
                .thenReturn(true);

        assertThatThrownBy(() -> inventoryService.createCategory(shopId, request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("name");
    }

    @Test
    @DisplayName("createCategory - saves with trimmed name")
    void createCategory_success() {
        UUID shopId = UUID.randomUUID();
        CategoryRequest request = new CategoryRequest();
        request.setName("  Clothing  ");

        doNothing().when(subscriptionGuard).requireActive(shopId);
        when(categoryRepository.existsByShopIdAndNameIgnoreCaseAndDeletedFalse(shopId, "  Clothing  "))
                .thenReturn(false);
        when(shopRepository.findById(shopId)).thenReturn(Optional.of(buildShop(shopId)));
        Category saved = Category.builder().id(UUID.randomUUID()).name("Clothing").build();
        when(categoryRepository.save(any())).thenReturn(saved);
        when(inventoryMapper.toCategoryResponse(saved)).thenReturn(null);

        inventoryService.createCategory(shopId, request);

        verify(categoryRepository).save(argThat(c -> "Clothing".equals(c.getName())));
    }

    // ── Product tests ────────────────────────────────────────────

    @Test
    @DisplayName("createProduct - throws on duplicate barcode")
    void createProduct_duplicateBarcode_throws() {
        UUID shopId = UUID.randomUUID();
        ProductRequest request = new ProductRequest();
        request.setName("Item"); request.setBarcode("1234567890");
        request.setPurchasePrice(BigDecimal.TEN); request.setSellingPrice(BigDecimal.valueOf(15));
        request.setGstPercentage(BigDecimal.ZERO); request.setUnit("PCS");

        doNothing().when(subscriptionGuard).requireActive(shopId);
        when(productRepository.existsByShopIdAndBarcodeAndDeletedFalse(shopId, "1234567890"))
                .thenReturn(true);

        assertThatThrownBy(() -> inventoryService.createProduct(shopId, request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("barcode");
    }

    @Test
    @DisplayName("deleteProduct - soft-deletes the product")
    void deleteProduct_setsDeletedTrue() {
        UUID shopId = UUID.randomUUID();
        Product product = buildProduct(shopId, BigDecimal.valueOf(10));
        UUID productId = product.getId();

        doNothing().when(subscriptionGuard).requireActive(shopId);
        when(productRepository.findByIdAndShopIdAndDeletedFalse(productId, shopId))
                .thenReturn(Optional.of(product));
        when(productRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        inventoryService.deleteProduct(shopId, productId);

        assertThat(product.isDeleted()).isTrue();
    }

    // ── Stock tests ───────────────────────────────────────────────

    @Test
    @DisplayName("adjustStock ADD - increases stock correctly")
    void adjustStock_add_increasesStock() {
        UUID shopId = UUID.randomUUID();
        Product product = buildProduct(shopId, BigDecimal.valueOf(10));
        UUID productId = product.getId();

        StockAdjustmentRequest request = new StockAdjustmentRequest();
        request.setType("ADD"); request.setQuantity(BigDecimal.valueOf(5));

        doNothing().when(subscriptionGuard).requireActive(shopId);
        when(productRepository.findByIdAndShopIdAndDeletedFalse(productId, shopId))
                .thenReturn(Optional.of(product));
        when(productRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(stockHistoryRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(inventoryMapper.toProductResponse(any())).thenReturn(
                ProductResponse.builder().stock(BigDecimal.valueOf(15)).build());

        ProductResponse result = inventoryService.adjustStock(shopId, productId, request);

        assertThat(product.getStock()).isEqualByComparingTo("15");
        assertThat(result.getStock()).isEqualByComparingTo("15");
    }

    @Test
    @DisplayName("adjustStock REMOVE - throws when insufficient stock")
    void adjustStock_remove_insufficientStock_throws() {
        UUID shopId = UUID.randomUUID();
        Product product = buildProduct(shopId, BigDecimal.valueOf(3));
        UUID productId = product.getId();

        StockAdjustmentRequest request = new StockAdjustmentRequest();
        request.setType("REMOVE"); request.setQuantity(BigDecimal.valueOf(10));

        doNothing().when(subscriptionGuard).requireActive(shopId);
        when(productRepository.findByIdAndShopIdAndDeletedFalse(productId, shopId))
                .thenReturn(Optional.of(product));

        assertThatThrownBy(() -> inventoryService.adjustStock(shopId, productId, request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Insufficient stock");
    }

    @Test
    @DisplayName("adjustStock - throws on invalid adjustment type")
    void adjustStock_invalidType_throws() {
        UUID shopId = UUID.randomUUID();
        Product product = buildProduct(shopId, BigDecimal.valueOf(10));
        UUID productId = product.getId();

        StockAdjustmentRequest request = new StockAdjustmentRequest();
        request.setType("INVALID"); request.setQuantity(BigDecimal.ONE);

        doNothing().when(subscriptionGuard).requireActive(shopId);
        when(productRepository.findByIdAndShopIdAndDeletedFalse(productId, shopId))
                .thenReturn(Optional.of(product));

        assertThatThrownBy(() -> inventoryService.adjustStock(shopId, productId, request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Invalid adjustment type");
    }

    @Test
    @DisplayName("reduceStock - throws when stock goes negative")
    void reduceStock_insufficientStock_throws() {
        UUID shopId = UUID.randomUUID();
        Product product = buildProduct(shopId, BigDecimal.valueOf(2));
        UUID productId = product.getId();

        when(productRepository.findByIdAndShopIdAndDeletedFalse(productId, shopId))
                .thenReturn(Optional.of(product));

        assertThatThrownBy(() ->
                inventoryService.reduceStock(shopId, productId, BigDecimal.valueOf(5), "INVOICE", null))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Insufficient stock");
    }

    @Test
    @DisplayName("getProduct - throws when not found")
    void getProduct_notFound_throws() {
        UUID shopId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        when(productRepository.findByIdAndShopIdAndDeletedFalse(productId, shopId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> inventoryService.getProduct(shopId, productId))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
