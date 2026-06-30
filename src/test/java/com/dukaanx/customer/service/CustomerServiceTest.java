package com.dukaanx.customer.service;

import com.dukaanx.audit.service.AuditService;
import com.dukaanx.common.exception.BusinessException;
import com.dukaanx.common.exception.DuplicateResourceException;
import com.dukaanx.common.exception.ResourceNotFoundException;
import com.dukaanx.customer.dto.CustomerRequest;
import com.dukaanx.customer.dto.RecordPaymentRequest;
import com.dukaanx.customer.entity.Customer;
import com.dukaanx.customer.mapper.CustomerMapper;
import com.dukaanx.customer.repository.CustomerLedgerRepository;
import com.dukaanx.customer.repository.CustomerRepository;
import com.dukaanx.customer.serviceimpl.CustomerServiceImpl;
import com.dukaanx.shop.entity.Shop;
import com.dukaanx.shop.repository.ShopRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CustomerService Unit Tests")
class CustomerServiceTest {

    @Mock private CustomerRepository customerRepository;
    @Mock private CustomerLedgerRepository ledgerRepository;
    @Mock private ShopRepository shopRepository;
    @Mock private CustomerMapper customerMapper;
    @Mock private AuditService auditService;

    @InjectMocks private CustomerServiceImpl customerService;

    private Customer buildCustomer(UUID shopId, BigDecimal outstanding) {
        return Customer.builder()
                .id(UUID.randomUUID())
                .shop(Shop.builder().id(shopId).build())
                .name("Suresh Patel")
                .mobile("9988776655")
                .totalPurchase(BigDecimal.valueOf(10000))
                .outstandingBalance(outstanding)
                .active(true)
                .build();
    }

    @Test
    @DisplayName("createCustomer - throws on duplicate mobile")
    void createCustomer_duplicateMobile_throws() {
        UUID shopId = UUID.randomUUID();
        CustomerRequest req = new CustomerRequest();
        req.setName("Suresh"); req.setMobile("9988776655");

        when(customerRepository.existsByShopIdAndMobileAndDeletedFalse(shopId, "9988776655"))
                .thenReturn(true);

        assertThatThrownBy(() -> customerService.createCustomer(shopId, req))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("9988776655");
    }

    @Test
    @DisplayName("createCustomer - trims name before saving")
    void createCustomer_trimsName() {
        UUID shopId = UUID.randomUUID();
        CustomerRequest req = new CustomerRequest();
        req.setName("  Suresh Patel  "); req.setMobile("9988776655");

        when(customerRepository.existsByShopIdAndMobileAndDeletedFalse(shopId, "9988776655"))
                .thenReturn(false);
        when(shopRepository.findById(shopId))
                .thenReturn(Optional.of(Shop.builder().id(shopId).build()));
        Customer saved = buildCustomer(shopId, BigDecimal.ZERO);
        saved.setName("Suresh Patel");
        when(customerRepository.save(any())).thenReturn(saved);
        when(customerMapper.toResponse(saved)).thenReturn(null);

        customerService.createCustomer(shopId, req);

        verify(customerRepository).save(argThat(c -> "Suresh Patel".equals(c.getName())));
    }

    @Test
    @DisplayName("deleteCustomer - throws when outstanding balance > 0")
    void deleteCustomer_withOutstanding_throws() {
        UUID shopId = UUID.randomUUID();
        Customer customer = buildCustomer(shopId, BigDecimal.valueOf(5000));

        when(customerRepository.findByIdAndShopIdAndDeletedFalse(customer.getId(), shopId))
                .thenReturn(Optional.of(customer));

        assertThatThrownBy(() -> customerService.deleteCustomer(shopId, customer.getId()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("outstanding balance");
    }

    @Test
    @DisplayName("deleteCustomer - soft-deletes when no outstanding balance")
    void deleteCustomer_noOutstanding_succeeds() {
        UUID shopId = UUID.randomUUID();
        Customer customer = buildCustomer(shopId, BigDecimal.ZERO);

        when(customerRepository.findByIdAndShopIdAndDeletedFalse(customer.getId(), shopId))
                .thenReturn(Optional.of(customer));
        when(customerRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        customerService.deleteCustomer(shopId, customer.getId());

        assertThat(customer.isDeleted()).isTrue();
    }

    @Test
    @DisplayName("recordPayment - throws when payment exceeds outstanding")
    void recordPayment_excessAmount_throws() {
        UUID shopId = UUID.randomUUID();
        Customer customer = buildCustomer(shopId, BigDecimal.valueOf(3000));
        RecordPaymentRequest req = new RecordPaymentRequest();
        req.setAmount(BigDecimal.valueOf(5000)); req.setPaymentMode("CASH");
        req.setTransactionDate(LocalDate.now());

        when(customerRepository.findByIdAndShopIdAndDeletedFalse(customer.getId(), shopId))
                .thenReturn(Optional.of(customer));

        assertThatThrownBy(() -> customerService.recordPayment(shopId, customer.getId(), req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("exceeds outstanding");
    }

    @Test
    @DisplayName("recordPayment - reduces outstanding balance correctly")
    void recordPayment_reducesBalance() {
        UUID shopId = UUID.randomUUID();
        Customer customer = buildCustomer(shopId, BigDecimal.valueOf(5000));
        RecordPaymentRequest req = new RecordPaymentRequest();
        req.setAmount(BigDecimal.valueOf(2000)); req.setPaymentMode("UPI");
        req.setTransactionDate(LocalDate.now());

        when(customerRepository.findByIdAndShopIdAndDeletedFalse(customer.getId(), shopId))
                .thenReturn(Optional.of(customer));
        when(customerRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(customerRepository.getReferenceById(customer.getId())).thenReturn(customer);
        when(ledgerRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(customerMapper.toResponse(any())).thenReturn(null);

        customerService.recordPayment(shopId, customer.getId(), req);

        assertThat(customer.getOutstandingBalance()).isEqualByComparingTo("3000");
    }

    @Test
    @DisplayName("getCustomer - throws when not found")
    void getCustomer_notFound_throws() {
        UUID shopId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();

        when(customerRepository.findByIdAndShopIdAndDeletedFalse(customerId, shopId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> customerService.getCustomer(shopId, customerId))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Customer not found");
    }
}
