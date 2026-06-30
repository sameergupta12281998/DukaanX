package com.dukaanx.purchase.service;

import com.dukaanx.audit.service.AuditService;
import com.dukaanx.common.exception.BusinessException;
import com.dukaanx.common.exception.DuplicateResourceException;
import com.dukaanx.common.exception.ResourceNotFoundException;
import com.dukaanx.inventory.repository.ProductRepository;
import com.dukaanx.inventory.service.InventoryService;
import com.dukaanx.purchase.dto.SupplierRequest;
import com.dukaanx.purchase.entity.Purchase;
import com.dukaanx.purchase.entity.Supplier;
import com.dukaanx.purchase.mapper.PurchaseMapper;
import com.dukaanx.purchase.repository.PurchaseRepository;
import com.dukaanx.purchase.repository.SupplierRepository;
import com.dukaanx.purchase.serviceimpl.PurchaseServiceImpl;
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
@DisplayName("PurchaseService Unit Tests")
class PurchaseServiceTest {

    @Mock private PurchaseRepository purchaseRepository;
    @Mock private SupplierRepository supplierRepository;
    @Mock private ShopRepository shopRepository;
    @Mock private ProductRepository productRepository;
    @Mock private InventoryService inventoryService;
    @Mock private PurchaseMapper purchaseMapper;
    @Mock private AuditService auditService;
    @Mock private SubscriptionGuard subscriptionGuard;

    @InjectMocks private PurchaseServiceImpl purchaseService;

    private Supplier buildSupplier(UUID shopId) {
        return Supplier.builder()
                .id(UUID.randomUUID()).shop(Shop.builder().id(shopId).build())
                .name("Raj Distributors").mobile("9876543210")
                .outstandingPayable(BigDecimal.ZERO).active(true).build();
    }

    @Test
    @DisplayName("createSupplier - throws on duplicate mobile")
    void createSupplier_duplicateMobile_throws() {
        UUID shopId = UUID.randomUUID();
        SupplierRequest req = new SupplierRequest();
        req.setName("Raj Dist"); req.setMobile("9876543210");

        doNothing().when(subscriptionGuard).requireActive(shopId);
        when(supplierRepository.existsByShopIdAndMobileAndDeletedFalse(shopId, "9876543210"))
                .thenReturn(true);

        assertThatThrownBy(() -> purchaseService.createSupplier(shopId, req))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("9876543210");
    }

    @Test
    @DisplayName("createSupplier - saves with trimmed name")
    void createSupplier_trimsName() {
        UUID shopId = UUID.randomUUID();
        SupplierRequest req = new SupplierRequest();
        req.setName("  Raj Distributors  "); req.setMobile("9876543210");

        doNothing().when(subscriptionGuard).requireActive(shopId);
        when(supplierRepository.existsByShopIdAndMobileAndDeletedFalse(shopId, "9876543210"))
                .thenReturn(false);
        when(shopRepository.findById(shopId))
                .thenReturn(Optional.of(Shop.builder().id(shopId).build()));
        Supplier saved = buildSupplier(shopId);
        when(supplierRepository.save(any())).thenReturn(saved);
        when(purchaseMapper.toSupplierResponse(saved)).thenReturn(null);

        purchaseService.createSupplier(shopId, req);

        verify(supplierRepository).save(argThat(s -> "Raj Distributors".equals(s.getName())));
    }

    @Test
    @DisplayName("deleteSupplier - throws when outstanding payable > 0")
    void deleteSupplier_withOutstanding_throws() {
        UUID shopId = UUID.randomUUID();
        Supplier supplier = buildSupplier(shopId);
        supplier.setOutstandingPayable(BigDecimal.valueOf(5000));

        doNothing().when(subscriptionGuard).requireActive(shopId);
        when(supplierRepository.findByIdAndShopIdAndDeletedFalse(supplier.getId(), shopId))
                .thenReturn(Optional.of(supplier));

        assertThatThrownBy(() -> purchaseService.deleteSupplier(shopId, supplier.getId()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("outstanding payable");
    }

    @Test
    @DisplayName("deletePurchase - throws when already deleted")
    void deletePurchase_alreadyDeleted_throws() {
        UUID shopId = UUID.randomUUID();
        UUID purchaseId = UUID.randomUUID();
        Purchase purchase = Purchase.builder().id(purchaseId).build();
        purchase.setDeleted(true);

        doNothing().when(subscriptionGuard).requireActive(shopId);
        when(purchaseRepository.findByIdAndShopIdWithItems(purchaseId, shopId))
                .thenReturn(Optional.of(purchase));

        assertThatThrownBy(() ->
                purchaseService.deletePurchase(shopId, purchaseId, "Test reason"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("already deleted");
    }

    @Test
    @DisplayName("getPurchase - throws when not found")
    void getPurchase_notFound_throws() {
        UUID shopId = UUID.randomUUID();
        UUID purchaseId = UUID.randomUUID();

        when(purchaseRepository.findByIdAndShopIdWithItems(purchaseId, shopId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> purchaseService.getPurchase(shopId, purchaseId))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Purchase not found");
    }
}
