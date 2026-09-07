package com.dukaanx.billing.service;

import com.dukaanx.billing.dto.InvoiceRequest;
import com.dukaanx.billing.dto.InvoiceItemRequest;
import com.dukaanx.billing.dto.InvoiceResponse;
import com.dukaanx.billing.dto.RecordInvoicePaymentRequest;
import com.dukaanx.billing.entity.Invoice;
import com.dukaanx.billing.entity.InvoiceItem;
import com.dukaanx.billing.mapper.BillingMapper;
import com.dukaanx.billing.repository.EstimateRepository;
import com.dukaanx.billing.repository.InvoiceRepository;
import com.dukaanx.billing.serviceimpl.BillingServiceImpl;
import com.dukaanx.common.exception.BusinessException;
import com.dukaanx.common.exception.ResourceNotFoundException;
import com.dukaanx.customer.repository.CustomerRepository;
import com.dukaanx.customer.service.CustomerService;
import com.dukaanx.inventory.entity.Product;
import com.dukaanx.inventory.repository.ProductRepository;
import com.dukaanx.inventory.service.InventoryService;
import com.dukaanx.notification.service.NotificationService;
import com.dukaanx.shop.entity.Shop;
import com.dukaanx.shop.service.ShopService;
import com.dukaanx.subscription.validator.SubscriptionGuard;
import com.dukaanx.audit.service.AuditService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("BillingService Unit Tests")
class BillingServiceTest {

    @Mock private InvoiceRepository invoiceRepository;
    @Mock private EstimateRepository estimateRepository;
    @Mock private CustomerRepository customerRepository;
    @Mock private ProductRepository productRepository;
    @Mock private CustomerService customerService;
    @Mock private InventoryService inventoryService;
    @Mock private ShopService shopService;
    @Mock private NotificationService notificationService;
    @Mock private BillingMapper billingMapper;
    @Mock private AuditService auditService;
    @Mock private SubscriptionGuard subscriptionGuard;

    @InjectMocks private BillingServiceImpl billingService;

    private InvoiceItemRequest itemRequest() {
        InvoiceItemRequest r = new InvoiceItemRequest();
        r.setProductName("Test Product"); r.setUnit("PCS");
        r.setQuantity(BigDecimal.ONE); r.setUnitPrice(BigDecimal.valueOf(100));
        r.setGstPercent(BigDecimal.ZERO); r.setDiscountPercent(BigDecimal.ZERO);
        return r;
    }

    @Test
    @DisplayName("createInvoice - retried clientRequestId returns existing invoice, no duplicate created")
    void createInvoice_repeatedClientRequestId_isIdempotent() {
        UUID shopId = UUID.randomUUID();
        String clientRequestId = "offline-bill-123";
        InvoiceRequest req = new InvoiceRequest();
        req.setInvoiceDate(LocalDate.now());
        req.setPaymentMode("CASH");
        req.setPaidAmount(BigDecimal.valueOf(100));
        req.setItems(List.of(itemRequest()));
        req.setClientRequestId(clientRequestId);

        Invoice existing = Invoice.builder().id(UUID.randomUUID())
                .invoiceNumber("INV-00007").status("PAID")
                .grandTotal(BigDecimal.valueOf(100)).paidAmount(BigDecimal.valueOf(100))
                .balanceAmount(BigDecimal.ZERO).clientRequestId(clientRequestId)
                .items(List.of()).build();
        when(invoiceRepository.findByShopIdAndClientRequestId(shopId, clientRequestId))
                .thenReturn(Optional.of(existing));
        when(billingMapper.toInvoiceResponse(existing))
                .thenReturn(InvoiceResponse.builder().id(existing.getId()).invoiceNumber("INV-00007").build());

        InvoiceResponse response = billingService.createInvoice(shopId, req);

        assertThat(response.getInvoiceNumber()).isEqualTo("INV-00007");
        verify(invoiceRepository, never()).save(any());
        verify(subscriptionGuard, never()).requireActive(any());
        verify(inventoryService, never()).reduceStock(any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("createInvoice - PAID status when paidAmount equals grandTotal")
    void createInvoice_paidStatus_whenFullyPaid() {
        UUID shopId = UUID.randomUUID();
        InvoiceRequest req = new InvoiceRequest();
        req.setInvoiceDate(LocalDate.now());
        req.setPaymentMode("CASH");
        req.setPaidAmount(BigDecimal.valueOf(100));
        req.setItems(List.of(itemRequest()));

        doNothing().when(subscriptionGuard).requireActive(shopId);
        when(shopService.getShopEntity(shopId)).thenReturn(Shop.builder().id(shopId).build());
        when(shopService.generateNextInvoiceNumber(shopId)).thenReturn("INV-00001");
        when(productRepository.findByShopIdAndNameIgnoreCaseAndDeletedFalse(any(), any())).thenReturn(Optional.empty());
        when(productRepository.save(any())).thenAnswer(inv -> {
            Product p = inv.getArgument(0);
            p.setId(UUID.randomUUID());
            return p;
        });
        Invoice saved = Invoice.builder().id(UUID.randomUUID())
                .invoiceNumber("INV-00001").status("PAID")
                .grandTotal(BigDecimal.valueOf(100)).paidAmount(BigDecimal.valueOf(100))
                .balanceAmount(BigDecimal.ZERO).build();
        when(invoiceRepository.save(any())).thenReturn(saved);
        when(billingMapper.toInvoiceResponse(any())).thenReturn(InvoiceResponse.builder().build());

        billingService.createInvoice(shopId, req);

        verify(invoiceRepository).save(argThat(inv -> "PAID".equals(inv.getStatus())));
    }

    @Test
    @DisplayName("createInvoice - PARTIALLY_PAID when partial amount given")
    void createInvoice_partiallyPaid() {
        UUID shopId = UUID.randomUUID();
        InvoiceRequest req = new InvoiceRequest();
        req.setInvoiceDate(LocalDate.now());
        req.setPaymentMode("SPLIT");
        req.setPaidAmount(BigDecimal.valueOf(50));
        req.setItems(List.of(itemRequest()));

        doNothing().when(subscriptionGuard).requireActive(shopId);
        when(shopService.getShopEntity(shopId)).thenReturn(Shop.builder().id(shopId).build());
        when(shopService.generateNextInvoiceNumber(shopId)).thenReturn("INV-00002");
        when(productRepository.findByShopIdAndNameIgnoreCaseAndDeletedFalse(any(), any())).thenReturn(Optional.empty());
        when(productRepository.save(any())).thenAnswer(inv -> {
            Product p = inv.getArgument(0);
            p.setId(UUID.randomUUID());
            return p;
        });
        when(invoiceRepository.save(any())).thenAnswer(inv -> {
            Invoice i = inv.getArgument(0);
            i = Invoice.builder().id(UUID.randomUUID()).invoiceNumber("INV-00002")
                    .status(i.getStatus()).grandTotal(i.getGrandTotal())
                    .paidAmount(i.getPaidAmount()).balanceAmount(i.getBalanceAmount())
                    .build();
            return i;
        });
        when(billingMapper.toInvoiceResponse(any())).thenReturn(InvoiceResponse.builder().build());

        billingService.createInvoice(shopId, req);

        verify(invoiceRepository).save(argThat(inv -> "PARTIALLY_PAID".equals(inv.getStatus())));
    }

    @Test
    @DisplayName("recordPayment - throws when payment exceeds balance")
    void recordPayment_excessAmount_throws() {
        UUID shopId = UUID.randomUUID();
        UUID invoiceId = UUID.randomUUID();
        Invoice invoice = Invoice.builder().id(invoiceId)
                .status("PARTIALLY_PAID").grandTotal(BigDecimal.valueOf(200))
                .paidAmount(BigDecimal.valueOf(100)).balanceAmount(BigDecimal.valueOf(100))
                .build();

        when(invoiceRepository.findByIdAndShopIdWithItems(invoiceId, shopId))
                .thenReturn(Optional.of(invoice));
        RecordInvoicePaymentRequest req = new RecordInvoicePaymentRequest();
        req.setAmount(BigDecimal.valueOf(200)); req.setPaymentMode("CASH");

        assertThatThrownBy(() -> billingService.recordPayment(shopId, invoiceId, req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("exceeds balance");
    }

    @Test
    @DisplayName("deleteInvoice - throws when already deleted")
    void deleteInvoice_alreadyDeleted_throws() {
        UUID shopId = UUID.randomUUID();
        UUID invoiceId = UUID.randomUUID();
        Invoice invoice = Invoice.builder().id(invoiceId).build();
        invoice.setDeleted(true);

        when(invoiceRepository.findByIdAndShopIdWithItems(invoiceId, shopId))
                .thenReturn(Optional.of(invoice));
        doNothing().when(subscriptionGuard).requireActive(shopId);

        assertThatThrownBy(() -> billingService.deleteInvoice(shopId, invoiceId, "Duplicate"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("already deleted");
    }

    @Test
    @DisplayName("getInvoice - throws when not found")
    void getInvoice_notFound_throws() {
        UUID shopId = UUID.randomUUID();
        UUID invoiceId = UUID.randomUUID();
        when(invoiceRepository.findByIdAndShopIdWithItems(invoiceId, shopId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> billingService.getInvoice(shopId, invoiceId))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Invoice not found");
    }
}
