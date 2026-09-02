package com.dukaanx.customer.serviceimpl;

import com.dukaanx.audit.service.AuditService;
import com.dukaanx.common.exception.BusinessException;
import com.dukaanx.common.exception.DuplicateResourceException;
import com.dukaanx.common.exception.ResourceNotFoundException;
import com.dukaanx.common.response.PagedResponse;
import com.dukaanx.customer.dto.*;
import com.dukaanx.customer.entity.Customer;
import com.dukaanx.customer.entity.CustomerLedger;
import com.dukaanx.customer.mapper.CustomerMapper;
import com.dukaanx.customer.repository.CustomerLedgerRepository;
import com.dukaanx.customer.repository.CustomerRepository;
import com.dukaanx.customer.service.CustomerService;
import com.dukaanx.customer.specification.CustomerSpecification;
import com.dukaanx.shop.repository.ShopRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CustomerServiceImpl implements CustomerService {

    private static final Set<String> PAYMENT_MODES =
            Set.of("CASH", "UPI", "CARD", "BANK_TRANSFER", "CHEQUE");

    private final CustomerRepository customerRepository;
    private final CustomerLedgerRepository ledgerRepository;
    private final ShopRepository shopRepository;
    private final CustomerMapper customerMapper;
    private final AuditService auditService;

    @Override
    @Transactional
    public CustomerResponse createCustomer(UUID shopId, CustomerRequest request) {
        if (customerRepository.existsByShopIdAndMobileAndDeletedFalse(shopId, request.getMobile())) {
            throw new DuplicateResourceException(
                    "Customer with mobile " + request.getMobile() + " already exists");
        }
        var shop = shopRepository.findById(shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Shop not found"));
        var customer = Customer.builder()
                .shop(shop)
                .name(request.getName().trim())
                .mobile(request.getMobile())
                .email(request.getEmail())
                .address(request.getAddress())
                .city(request.getCity())
                .state(request.getState())
                .pincode(request.getPincode())
                .gstNumber(request.getGstNumber())
                .notes(request.getNotes())
                .build();
        customer = customerRepository.save(customer);
        auditService.log("CUSTOMER_CREATED", "Customer", customer.getId().toString(),
                "Created customer: " + customer.getName());
        return customerMapper.toResponse(customer);
    }

    @Override
    @Transactional
    public CustomerResponse updateCustomer(UUID shopId, UUID customerId, CustomerRequest request) {
        var customer = findCustomer(shopId, customerId);
        if (customerRepository.existsByShopIdAndMobileAndIdNotAndDeletedFalse(
                shopId, request.getMobile(), customerId)) {
            throw new DuplicateResourceException(
                    "Mobile number already used by another customer");
        }
        customerMapper.updateFromRequest(request, customer);
        customer.setName(request.getName().trim());
        customer = customerRepository.save(customer);
        auditService.log("CUSTOMER_UPDATED", "Customer", customerId.toString(),
                "Updated customer: " + customer.getName());
        return customerMapper.toResponse(customer);
    }

    @Override
    public CustomerResponse getCustomer(UUID shopId, UUID customerId) {
        return customerMapper.toResponse(findCustomer(shopId, customerId));
    }

    @Override
    public PagedResponse<CustomerSummaryResponse> getCustomers(
            UUID shopId, String keyword, Boolean hasOutstanding, Pageable pageable) {
        Specification<Customer> spec = CustomerSpecification.forShop(shopId);
        if (keyword != null && !keyword.isBlank()) {
            spec = spec.and(CustomerSpecification.nameOrMobileOrEmailContains(keyword.trim()));
        }
        if (Boolean.TRUE.equals(hasOutstanding)) {
            spec = spec.and(CustomerSpecification.hasOutstanding());
        }
        Page<Customer> page = customerRepository.findAll(spec, pageable);
        return PagedResponse.of(page, page.map(customerMapper::toSummaryResponse).getContent());
    }

    @Override
    public PagedResponse<CustomerSummaryResponse> getOutstandingCustomers(
            UUID shopId, Pageable pageable) {
        Page<Customer> page = customerRepository
                .findByShopIdAndOutstandingBalanceGreaterThanAndDeletedFalse(
                        shopId, BigDecimal.ZERO, pageable);
        return PagedResponse.of(page, page.map(customerMapper::toSummaryResponse).getContent());
    }

    @Override
    @Transactional
    public void deleteCustomer(UUID shopId, UUID customerId) {
        var customer = findCustomer(shopId, customerId);
        if (customer.getOutstandingBalance().compareTo(BigDecimal.ZERO) > 0) {
            throw new BusinessException(
                    "Cannot delete customer with outstanding balance of ₹"
                            + customer.getOutstandingBalance(), "OUTSTANDING_BALANCE_EXISTS");
        }
        customer.setDeleted(true);
        customerRepository.save(customer);
        auditService.log("CUSTOMER_DELETED", "Customer", customerId.toString(),
                "Deleted customer: " + customer.getName());
    }

    @Override
    @Transactional
    public CustomerResponse recordPayment(UUID shopId, UUID customerId,
                                          RecordPaymentRequest request) {
        if (!PAYMENT_MODES.contains(request.getPaymentMode())) {
            throw new BusinessException("Invalid payment mode: " + request.getPaymentMode(),
                    "INVALID_PAYMENT_MODE");
        }
        var customer = findCustomer(shopId, customerId);
        if (request.getAmount().compareTo(customer.getOutstandingBalance()) > 0) {
            throw new BusinessException(
                    "Payment amount exceeds outstanding balance of ₹"
                            + customer.getOutstandingBalance(), "EXCESS_PAYMENT");
        }
        BigDecimal newBalance = customer.getOutstandingBalance().subtract(request.getAmount());
        customer.setOutstandingBalance(newBalance);
        customer = customerRepository.save(customer);

        String description = request.getDescription() != null ? request.getDescription()
                : "Payment received via " + request.getPaymentMode();
        addLedgerEntry(shopId, customerId, "PAYMENT", request.getAmount(), newBalance,
                description, "PAYMENT", null, request.getPaymentMode(),
                request.getTransactionDate());
        awardPoints(shopId, customerId, request.getAmount());

        auditService.log("CUSTOMER_PAYMENT", "Customer", customerId.toString(),
                "Recorded payment of ₹" + request.getAmount() + " from " + customer.getName());
        return customerMapper.toResponse(customer);
    }

    @Override
    public CustomerResponse getCustomerByMobile(UUID shopId, String mobile) {
        Customer customer = customerRepository.findByShopIdAndMobileAndDeletedFalse(shopId, mobile)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", "mobile", mobile));
        return customerMapper.toResponse(customer);
    }

    @Override
    @Transactional
    public void awardPoints(UUID shopId, UUID customerId, BigDecimal amountPaid) {
        if (amountPaid == null || amountPaid.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        var shop = shopRepository.findById(shopId).orElse(null);
        if (shop == null || !shop.isLoyaltyEnabled()) {
            return;
        }
        BigDecimal rate = shop.getLoyaltyRupeesPerPoint();
        if (rate == null || rate.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        int pointsEarned = amountPaid.divide(rate, 0, java.math.RoundingMode.DOWN).intValue();
        if (pointsEarned <= 0) {
            return;
        }
        var customer = findCustomer(shopId, customerId);
        customer.setLoyaltyPoints(customer.getLoyaltyPoints() + pointsEarned);
        customerRepository.save(customer);
    }

    @Override
    public PagedResponse<LedgerEntryResponse> getLedger(
            UUID shopId, UUID customerId, Pageable pageable) {
        findCustomer(shopId, customerId);
        Page<CustomerLedger> page = ledgerRepository
                .findByCustomerIdOrderByTransactionDateDescCreatedAtDesc(customerId, pageable);
        return PagedResponse.of(page, page.map(customerMapper::toLedgerResponse).getContent());
    }

    @Override
    @Transactional
    public void recordSale(UUID shopId, UUID customerId, BigDecimal amount,
                           String invoiceNumber, UUID invoiceId, LocalDate date) {
        var customer = findCustomer(shopId, customerId);
        customer.setTotalPurchase(customer.getTotalPurchase().add(amount));
        customer.setOutstandingBalance(customer.getOutstandingBalance().add(amount));
        customerRepository.save(customer);
        addLedgerEntry(shopId, customerId, "SALE", amount, customer.getOutstandingBalance(),
                "Invoice " + invoiceNumber, "INVOICE", invoiceId, null, date);
    }

    @Override
    @Transactional
    public void recordReturn(UUID shopId, UUID customerId, BigDecimal amount,
                             String invoiceNumber, UUID invoiceId, LocalDate date) {
        var customer = findCustomer(shopId, customerId);
        customer.setTotalPurchase(customer.getTotalPurchase().subtract(amount));
        BigDecimal newBalance = customer.getOutstandingBalance().subtract(amount)
                .max(BigDecimal.ZERO);
        customer.setOutstandingBalance(newBalance);
        customerRepository.save(customer);
        addLedgerEntry(shopId, customerId, "RETURN", amount, newBalance,
                "Return for invoice " + invoiceNumber, "INVOICE", invoiceId, null, date);
    }

    @Override
    @Transactional
    public CustomerLedger addLedgerEntry(UUID shopId, UUID customerId, String transactionType,
                                         BigDecimal amount, BigDecimal newBalance,
                                         String description, String referenceType,
                                         UUID referenceId, String paymentMode, LocalDate date) {
        var customer = customerRepository.getReferenceById(customerId);
        return ledgerRepository.save(CustomerLedger.builder()
                .shopId(shopId)
                .customer(customer)
                .transactionType(transactionType)
                .amount(amount)
                .balance(newBalance)
                .description(description)
                .referenceType(referenceType)
                .referenceId(referenceId)
                .paymentMode(paymentMode)
                .transactionDate(date)
                .build());
    }

    private Customer findCustomer(UUID shopId, UUID customerId) {
        return customerRepository.findByIdAndShopIdAndDeletedFalse(customerId, shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
    }
}
