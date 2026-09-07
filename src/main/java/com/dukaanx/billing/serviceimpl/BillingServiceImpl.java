package com.dukaanx.billing.serviceimpl;

import com.dukaanx.audit.service.AuditService;
import com.dukaanx.billing.dto.*;
import com.dukaanx.billing.entity.*;
import com.dukaanx.billing.mapper.BillingMapper;
import com.dukaanx.billing.repository.EstimateRepository;
import com.dukaanx.billing.repository.InvoiceRepository;
import com.dukaanx.billing.service.BillingService;
import com.dukaanx.billing.specification.InvoiceSpecification;
import com.dukaanx.billing.util.InvoicePdfGenerator;
import com.dukaanx.common.exception.BusinessException;
import com.dukaanx.common.exception.ResourceNotFoundException;
import com.dukaanx.common.response.PagedResponse;
import com.dukaanx.customer.entity.Customer;
import com.dukaanx.customer.repository.CustomerRepository;
import com.dukaanx.customer.service.CustomerService;
import com.dukaanx.inventory.entity.Product;
import com.dukaanx.inventory.service.InventoryService;
import com.dukaanx.inventory.repository.ProductRepository;
import com.dukaanx.notification.service.NotificationService;
import com.dukaanx.shop.entity.Shop;
import com.dukaanx.shop.service.ShopService;
import com.dukaanx.subscription.validator.SubscriptionGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BillingServiceImpl implements BillingService {

    private static final Set<String> PAYMENT_MODES =
            Set.of("CASH", "CARD", "UPI", "CREDIT", "SPLIT");
    private static final BigDecimal TWO = BigDecimal.valueOf(2);

    private final InvoiceRepository invoiceRepository;
    private final EstimateRepository estimateRepository;
    private final CustomerRepository customerRepository;
    private final ProductRepository productRepository;
    private final CustomerService customerService;
    private final InventoryService inventoryService;
    private final ShopService shopService;
    private final NotificationService notificationService;
    private final BillingMapper billingMapper;
    private final AuditService auditService;
    private final SubscriptionGuard subscriptionGuard;
    private final InvoicePdfGenerator invoicePdfGenerator;

    // ── Invoice ─────────────────────────────────────────────────

    @Override
    @Transactional
    public InvoiceResponse createInvoice(UUID shopId, InvoiceRequest request) {
        if (StringUtils.hasText(request.getClientRequestId())) {
            Optional<Invoice> existing = invoiceRepository.findByShopIdAndClientRequestId(
                    shopId, request.getClientRequestId());
            if (existing.isPresent()) {
                // Same offline bill retried after a lost response (e.g. the sync POST
                // succeeded server-side but the app never saw the reply) — return the
                // invoice that already exists instead of creating a duplicate.
                return buildFullResponse(existing.get());
            }
        }

        subscriptionGuard.requireActive(shopId);
        validatePaymentMode(request.getPaymentMode(), PAYMENT_MODES);

        Shop shop = shopService.getShopEntity(shopId);
        if (request.isGstInvoice() && !StringUtils.hasText(shop.getGstNumber())) {
            throw new BusinessException(
                    "Add your shop's GST number in Profile before creating a GST invoice, "
                            + "or create this as a non-GST bill instead",
                    "SHOP_GST_NUMBER_MISSING");
        }

        Customer customer = null;
        String customerName = request.getCustomerName();
        String customerMobile = request.getCustomerMobile();
        if (request.getCustomerId() != null) {
            customer = customerRepository.findByIdAndShopIdAndDeletedFalse(
                    request.getCustomerId(), shopId)
                    .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
            customerName = customer.getName();
            customerMobile = customer.getMobile();
        } else if (customerMobile != null && !customerMobile.isBlank()) {
            // Walk-in with a mobile number — match an existing customer by mobile,
            // or auto-create one, so repeat walk-ins are tracked instead of staying anonymous every time.
            Optional<Customer> existing = customerRepository.findByShopIdAndMobileAndDeletedFalse(shopId, customerMobile);
            if (existing.isPresent()) {
                customer = existing.get();
            } else {
                customer = customerRepository.save(Customer.builder()
                        .shop(shop)
                        .name((customerName == null || customerName.isBlank()) ? "Walk-in Customer" : customerName)
                        .mobile(customerMobile)
                        .build());
            }
            customerName = customer.getName();
        }
        if (customerName == null || customerName.isBlank()) {
            customerName = "Walk-in Customer";
        }
        if (customer != null) {
            customer.setVisitCount(customer.getVisitCount() + 1);
            customer = customerRepository.save(customer);
        }

        String invoiceNumber = shopService.generateNextInvoiceNumber(shopId);
        boolean interState = resolveInterState(shop, customer, request.getPlaceOfSupply());
        List<InvoiceItem> items = buildInvoiceItems(request.getItems(), request.isGstInvoice(), interState);
        Set<UUID> autoCreatedProductIds = addNewItemsToCatalog(shopId, shop, items, request.isGstInvoice());

        BigDecimal subtotal = items.stream().map(i -> i.getUnitPrice()
                .multiply(i.getQuantity()).subtract(i.getDiscountAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal discountAmount = items.stream().map(InvoiceItem::getDiscountAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal taxableAmount = items.stream().map(InvoiceItem::getTaxableAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal cgst = items.stream().map(InvoiceItem::getCgst)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal sgst = items.stream().map(InvoiceItem::getSgst)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal igst = items.stream().map(InvoiceItem::getIgst)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalGst = cgst.add(sgst).add(igst);
        BigDecimal grandTotal = taxableAmount.add(totalGst);

        BigDecimal paidAmount = request.getPaidAmount().min(grandTotal);
        BigDecimal balanceAmount = grandTotal.subtract(paidAmount);

        String status = computeInvoiceStatus(paidAmount, grandTotal,
                request.getPaymentMode());

        Invoice invoice = Invoice.builder()
                .shop(shop)
                .customer(customer)
                .invoiceNumber(invoiceNumber)
                .invoiceDate(request.getInvoiceDate())
                .dueDate(request.getDueDate())
                .customerName(customerName)
                .customerMobile(customerMobile)
                .customerGst(request.getCustomerGst())
                .placeOfSupply(request.getPlaceOfSupply())
                .subtotal(subtotal)
                .discountAmount(discountAmount)
                .taxableAmount(taxableAmount)
                .cgst(cgst).sgst(sgst).igst(igst).totalGst(totalGst)
                .grandTotal(grandTotal)
                .paidAmount(paidAmount)
                .balanceAmount(balanceAmount)
                .paymentMode(request.getPaymentMode())
                .status(status)
                .gstInvoice(request.isGstInvoice())
                .notes(request.getNotes())
                .clientRequestId(request.getClientRequestId())
                .build();

        for (InvoiceItem item : items) {
            item.setInvoice(invoice);
        }
        invoice.getItems().addAll(items);
        invoice = invoiceRepository.save(invoice);

        // Reduce stock for each product item — skip items whose product was just
        // auto-created from this same bill, since no real stock was ever received for it.
        for (int i = 0; i < items.size(); i++) {
            InvoiceItem item = items.get(i);
            if (item.getProduct() != null && !autoCreatedProductIds.contains(item.getProduct().getId())) {
                inventoryService.reduceStock(shopId, item.getProduct().getId(),
                        item.getQuantity(), "INVOICE", invoice.getId());
            }
        }

        // Update customer ledger if credit sale
        if (customer != null && balanceAmount.compareTo(BigDecimal.ZERO) > 0) {
            customerService.recordSale(shopId, customer.getId(), balanceAmount,
                    invoiceNumber, invoice.getId(), request.getInvoiceDate());
        } else if (customer != null) {
            customerService.recordSale(shopId, customer.getId(), grandTotal,
                    invoiceNumber, invoice.getId(), request.getInvoiceDate());
            // immediately record payment — recordSale only added the sale to the
            // outstanding balance; the paid-in-full portion must be subtracted back off
            // here, or the customer's outstanding balance never reflects the payment.
            BigDecimal newBalance = customer.getOutstandingBalance()
                    .subtract(paidAmount).max(BigDecimal.ZERO);
            customer.setOutstandingBalance(newBalance);
            customerRepository.save(customer);
            customerService.addLedgerEntry(shopId, customer.getId(), "PAYMENT",
                    paidAmount, newBalance,
                    "Payment for " + invoiceNumber, "INVOICE", invoice.getId(),
                    request.getPaymentMode(), request.getInvoiceDate());
        }
        if (customer != null) {
            customerService.awardPoints(shopId, customer.getId(), paidAmount);
        }

        auditService.log("INVOICE_CREATED", "Invoice", invoice.getId().toString(),
                "Created invoice " + invoiceNumber + " for ₹" + grandTotal);
        return buildFullResponse(invoice);
    }

    @Override
    public InvoiceResponse getInvoice(UUID shopId, UUID invoiceId) {
        Invoice invoice = invoiceRepository.findByIdAndShopIdWithItems(invoiceId, shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found"));
        return buildFullResponse(invoice);
    }

    @Override
    public PagedResponse<InvoiceSummaryResponse> getInvoices(UUID shopId, UUID customerId,
            String status, LocalDate startDate, LocalDate endDate,
            String keyword, Boolean gstInvoice, Pageable pageable) {
        Specification<Invoice> spec = InvoiceSpecification.forShopActive(shopId);
        if (customerId != null) spec = spec.and(InvoiceSpecification.hasCustomer(customerId));
        if (status != null) spec = spec.and(InvoiceSpecification.hasStatus(status));
        if (startDate != null && endDate != null)
            spec = spec.and(InvoiceSpecification.dateRange(startDate, endDate));
        if (keyword != null && !keyword.isBlank())
            spec = spec.and(InvoiceSpecification.numberOrCustomerContains(keyword.trim()));
        if (gstInvoice != null)
            spec = spec.and(InvoiceSpecification.isGstInvoice(gstInvoice));
        Page<Invoice> page = invoiceRepository.findAll(spec, pageable);
        return PagedResponse.of(page, page.map(billingMapper::toInvoiceSummaryResponse).getContent());
    }

    @Override
    @Transactional
    public InvoiceResponse recordPayment(UUID shopId, UUID invoiceId,
                                         RecordInvoicePaymentRequest request) {
        subscriptionGuard.requireActive(shopId);
        Invoice invoice = findActiveInvoice(shopId, invoiceId);
        if ("PAID".equals(invoice.getStatus()) || "CANCELLED".equals(invoice.getStatus())) {
            throw new BusinessException("Invoice is already " + invoice.getStatus(),
                    "INVALID_INVOICE_STATUS");
        }
        BigDecimal remaining = invoice.getBalanceAmount();
        if (request.getAmount().compareTo(remaining) > 0) {
            throw new BusinessException(
                    "Payment ₹" + request.getAmount() + " exceeds balance ₹" + remaining,
                    "EXCESS_PAYMENT");
        }
        invoice.setPaidAmount(invoice.getPaidAmount().add(request.getAmount()));
        invoice.setBalanceAmount(invoice.getGrandTotal().subtract(invoice.getPaidAmount()));
        invoice.setStatus(computeInvoiceStatus(invoice.getPaidAmount(),
                invoice.getGrandTotal(), request.getPaymentMode()));
        invoice = invoiceRepository.save(invoice);

        if (invoice.getCustomer() != null) {
            customerService.addLedgerEntry(shopId, invoice.getCustomer().getId(), "PAYMENT",
                    request.getAmount(),
                    invoice.getCustomer().getOutstandingBalance().subtract(request.getAmount()),
                    "Payment for " + invoice.getInvoiceNumber(), "INVOICE",
                    invoiceId, request.getPaymentMode(), LocalDate.now());
            Customer c = invoice.getCustomer();
            c.setOutstandingBalance(c.getOutstandingBalance().subtract(request.getAmount())
                    .max(BigDecimal.ZERO));
            customerRepository.save(c);
            customerService.awardPoints(shopId, c.getId(), request.getAmount());
        }
        auditService.log("INVOICE_PAYMENT", "Invoice", invoiceId.toString(),
                "Recorded payment ₹" + request.getAmount() + " for " + invoice.getInvoiceNumber());
        return buildFullResponse(invoice);
    }

    @Override
    @Transactional
    public void deleteInvoice(UUID shopId, UUID invoiceId, String reason) {
        subscriptionGuard.requireActive(shopId);
        Invoice invoice = invoiceRepository.findByIdAndShopIdWithItems(invoiceId, shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found"));
        if (invoice.isDeleted()) throw new BusinessException("Invoice already deleted",
                "ALREADY_DELETED");
        if ("CANCELLED".equals(invoice.getStatus()))
            throw new BusinessException("Cannot delete a cancelled invoice", "INVALID_STATUS");

        // Restore stock
        for (InvoiceItem item : invoice.getItems()) {
            if (item.getProduct() != null) {
                inventoryService.restoreStock(shopId, item.getProduct().getId(),
                        item.getQuantity(), "INVOICE_DELETE", invoice.getId());
            }
        }
        // Reverse customer ledger
        if (invoice.getCustomer() != null && invoice.getBalanceAmount().compareTo(BigDecimal.ZERO) > 0) {
            customerService.recordReturn(shopId, invoice.getCustomer().getId(),
                    invoice.getBalanceAmount(), invoice.getInvoiceNumber(),
                    invoiceId, LocalDate.now());
        }

        invoice.setDeleted(true);
        invoice.setDeletionReason(reason);
        invoice.setDeletedAt(LocalDateTime.now());
        invoiceRepository.save(invoice);
        auditService.log("INVOICE_DELETED", "Invoice", invoiceId.toString(),
                "Deleted invoice " + invoice.getInvoiceNumber() + " — Reason: " + reason);
    }

    @Override
    @Transactional
    public InvoiceResponse restoreInvoice(UUID shopId, UUID invoiceId) {
        subscriptionGuard.requireActive(shopId);
        Invoice invoice = invoiceRepository.findByIdAndShopIdWithItems(invoiceId, shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found"));
        if (!invoice.isDeleted()) throw new BusinessException("Invoice is not deleted",
                "NOT_DELETED");

        // Re-reduce stock on restore
        for (InvoiceItem item : invoice.getItems()) {
            if (item.getProduct() != null) {
                inventoryService.reduceStock(shopId, item.getProduct().getId(),
                        item.getQuantity(), "INVOICE_RESTORE", invoice.getId());
            }
        }
        invoice.setDeleted(false);
        invoice.setDeletionReason(null);
        invoice.setDeletedAt(null);
        invoice = invoiceRepository.save(invoice);
        auditService.log("INVOICE_RESTORED", "Invoice", invoiceId.toString(),
                "Restored invoice " + invoice.getInvoiceNumber());
        return buildFullResponse(invoice);
    }

    @Override
    @Transactional
    public void cancelInvoice(UUID shopId, UUID invoiceId) {
        subscriptionGuard.requireActive(shopId);
        Invoice invoice = invoiceRepository.findByIdAndShopIdWithItems(invoiceId, shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found"));
        if (invoice.isDeleted() || "CANCELLED".equals(invoice.getStatus()))
            throw new BusinessException("Invoice cannot be cancelled", "INVALID_STATUS");

        for (InvoiceItem item : invoice.getItems()) {
            if (item.getProduct() != null) {
                inventoryService.restoreStock(shopId, item.getProduct().getId(),
                        item.getQuantity(), "INVOICE_CANCEL", invoice.getId());
            }
        }
        if (invoice.getCustomer() != null && invoice.getBalanceAmount().compareTo(BigDecimal.ZERO) > 0) {
            customerService.recordReturn(shopId, invoice.getCustomer().getId(),
                    invoice.getBalanceAmount(), invoice.getInvoiceNumber(),
                    invoiceId, LocalDate.now());
        }
        invoice.setStatus("CANCELLED");
        invoiceRepository.save(invoice);
        auditService.log("INVOICE_CANCELLED", "Invoice", invoiceId.toString(),
                "Cancelled invoice " + invoice.getInvoiceNumber());
    }

    @Override
    public PagedResponse<InvoiceSummaryResponse> getDeletedInvoices(UUID shopId, Pageable pageable) {
        Page<Invoice> page = invoiceRepository
                .findByShopIdAndDeletedTrueOrderByUpdatedAtDesc(shopId, pageable);
        return PagedResponse.of(page, page.map(billingMapper::toInvoiceSummaryResponse).getContent());
    }

    @Override
    public List<InvoiceSummaryResponse> getRecentInvoices(UUID shopId) {
        return invoiceRepository.findTop5ByShopIdAndDeletedFalseOrderByCreatedAtDesc(shopId)
                .stream().map(billingMapper::toInvoiceSummaryResponse).collect(Collectors.toList());
    }

    @Override
    public byte[] generateInvoicePdf(UUID shopId, UUID invoiceId) {
        Invoice invoice = invoiceRepository.findByIdAndShopIdWithItems(invoiceId, shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found"));
        Shop shop = shopService.getShopEntity(shopId);
        return invoicePdfGenerator.generate(invoice, shop);
    }

    @Override
    public void sendInvoiceWhatsApp(UUID shopId, UUID invoiceId) {
        Invoice invoice = invoiceRepository.findByIdAndShopIdWithItems(invoiceId, shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found"));
        String mobile = invoice.getCustomerMobile();
        if (mobile == null || mobile.isBlank())
            throw new BusinessException("No mobile number on invoice", "MISSING_MOBILE");
        notificationService.sendWhatsAppInvoice(mobile, invoice.getInvoiceNumber(),
                invoice.getGrandTotal().toString(), invoice.getCustomerName());
    }

    // ── Estimate ────────────────────────────────────────────────

    @Override
    @Transactional
    public EstimateResponse createEstimate(UUID shopId, EstimateRequest request) {
        subscriptionGuard.requireActive(shopId);
        Shop shop = shopService.getShopEntity(shopId);

        Customer customer = null;
        String customerName = request.getCustomerName();
        String customerMobile = request.getCustomerMobile();
        if (request.getCustomerId() != null) {
            customer = customerRepository.findByIdAndShopIdAndDeletedFalse(
                    request.getCustomerId(), shopId)
                    .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
            customerName = customer.getName();
            customerMobile = customer.getMobile();
        }

        String estimateNumber = shopService.generateNextEstimateNumber(shopId);
        boolean interState = resolveInterState(shop, customer, request.getPlaceOfSupply());
        List<InvoiceItem> invoiceItems = buildInvoiceItems(request.getItems(),
                request.isGstInvoice(), interState);

        BigDecimal subtotal = invoiceItems.stream()
                .map(i -> i.getUnitPrice().multiply(i.getQuantity()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal discountAmount = invoiceItems.stream().map(InvoiceItem::getDiscountAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalGst = invoiceItems.stream()
                .map(i -> i.getCgst().add(i.getSgst()).add(i.getIgst()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal grandTotal = subtotal.subtract(discountAmount).add(totalGst);

        List<EstimateItem> estimateItems = invoiceItems.stream()
                .map(i -> EstimateItem.builder()
                        .product(i.getProduct())
                        .productName(i.getProductName())
                        .unit(i.getUnit())
                        .barcode(i.getBarcode())
                        .quantity(i.getQuantity())
                        .unitPrice(i.getUnitPrice())
                        .discountPercent(i.getDiscountPercent())
                        .discountAmount(i.getDiscountAmount())
                        .taxableAmount(i.getTaxableAmount())
                        .gstPercent(i.getGstPercent())
                        .cgst(i.getCgst()).sgst(i.getSgst()).igst(i.getIgst())
                        .totalAmount(i.getTotalAmount())
                        .build())
                .collect(Collectors.toList());

        Estimate estimate = Estimate.builder()
                .shop(shop)
                .customer(customer)
                .estimateNumber(estimateNumber)
                .estimateDate(request.getEstimateDate())
                .validUntil(request.getValidUntil())
                .customerName(customerName)
                .customerMobile(customerMobile)
                .placeOfSupply(request.getPlaceOfSupply())
                .subtotal(subtotal)
                .discountAmount(discountAmount)
                .totalGst(totalGst)
                .grandTotal(grandTotal)
                .gstInvoice(request.isGstInvoice())
                .notes(request.getNotes())
                .status("DRAFT")
                .build();

        for (EstimateItem item : estimateItems) {
            item.setEstimate(estimate);
        }
        estimate.getItems().addAll(estimateItems);
        estimate = estimateRepository.save(estimate);
        auditService.log("ESTIMATE_CREATED", "Estimate", estimate.getId().toString(),
                "Created estimate " + estimateNumber);
        return buildEstimateResponse(estimate);
    }

    @Override
    public EstimateResponse getEstimate(UUID shopId, UUID estimateId) {
        Estimate estimate = estimateRepository.findByIdAndShopIdWithItems(estimateId, shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Estimate not found"));
        return buildEstimateResponse(estimate);
    }

    @Override
    public PagedResponse<EstimateResponse> getEstimates(UUID shopId, UUID customerId,
            String status, LocalDate startDate, LocalDate endDate, Pageable pageable) {
        Specification<Estimate> spec = (root, query, cb) -> cb.and(
                cb.equal(root.get("shop").get("id"), shopId),
                cb.isFalse(root.get("deleted")));
        if (customerId != null) {
            final UUID cid = customerId;
            spec = spec.and((root, query, cb) -> cb.equal(root.get("customer").get("id"), cid));
        }
        if (status != null) {
            final String s = status;
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), s));
        }
        if (startDate != null && endDate != null) {
            final LocalDate sd = startDate, ed = endDate;
            spec = spec.and((root, query, cb) -> cb.between(root.get("estimateDate"), sd, ed));
        }
        Page<Estimate> page = estimateRepository.findAll(spec, pageable);
        return PagedResponse.of(page, page.map(this::buildEstimateResponse).getContent());
    }

    @Override
    @Transactional
    public EstimateResponse updateEstimate(UUID shopId, UUID estimateId, EstimateRequest request) {
        subscriptionGuard.requireActive(shopId);
        Estimate estimate = estimateRepository.findByIdAndShopIdWithItems(estimateId, shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Estimate not found"));
        if (!Set.of("DRAFT", "SENT").contains(estimate.getStatus()))
            throw new BusinessException("Estimate cannot be edited in status: " + estimate.getStatus(),
                    "INVALID_ESTIMATE_STATUS");

        estimate.getItems().clear();
        boolean interState = resolveInterState(estimate.getShop(), estimate.getCustomer(),
                request.getPlaceOfSupply());
        List<InvoiceItem> newItems = buildInvoiceItems(request.getItems(), request.isGstInvoice(),
                interState);
        List<EstimateItem> estimateItems = newItems.stream()
                .map(i -> EstimateItem.builder()
                        .estimate(estimate).product(i.getProduct())
                        .productName(i.getProductName()).unit(i.getUnit()).barcode(i.getBarcode())
                        .quantity(i.getQuantity()).unitPrice(i.getUnitPrice())
                        .discountPercent(i.getDiscountPercent()).discountAmount(i.getDiscountAmount())
                        .taxableAmount(i.getTaxableAmount()).gstPercent(i.getGstPercent())
                        .cgst(i.getCgst()).sgst(i.getSgst()).igst(i.getIgst())
                        .totalAmount(i.getTotalAmount()).build())
                .collect(Collectors.toList());
        estimate.getItems().addAll(estimateItems);

        BigDecimal subtotal = newItems.stream()
                .map(i -> i.getUnitPrice().multiply(i.getQuantity()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal discountAmount = newItems.stream().map(InvoiceItem::getDiscountAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalGst = newItems.stream()
                .map(i -> i.getCgst().add(i.getSgst()).add(i.getIgst()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        estimate.setSubtotal(subtotal);
        estimate.setDiscountAmount(discountAmount);
        estimate.setTotalGst(totalGst);
        estimate.setGrandTotal(subtotal.subtract(discountAmount).add(totalGst));
        estimate.setEstimateDate(request.getEstimateDate());
        estimate.setValidUntil(request.getValidUntil());
        estimate.setPlaceOfSupply(request.getPlaceOfSupply());
        estimate.setNotes(request.getNotes());
        Estimate saved = estimateRepository.save(estimate);
        return buildEstimateResponse(saved);
    }

    @Override
    @Transactional
    public InvoiceResponse convertEstimate(UUID shopId, UUID estimateId,
                                           ConvertEstimateRequest request) {
        subscriptionGuard.requireActive(shopId);
        Estimate estimate = estimateRepository.findByIdAndShopIdWithItems(estimateId, shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Estimate not found"));
        if ("CONVERTED".equals(estimate.getStatus()))
            throw new BusinessException("Estimate already converted", "ALREADY_CONVERTED");

        InvoiceRequest invoiceRequest = new InvoiceRequest();
        invoiceRequest.setCustomerId(estimate.getCustomer() != null
                ? estimate.getCustomer().getId() : null);
        invoiceRequest.setCustomerName(estimate.getCustomerName());
        invoiceRequest.setCustomerMobile(estimate.getCustomerMobile());
        invoiceRequest.setPlaceOfSupply(estimate.getPlaceOfSupply());
        invoiceRequest.setInvoiceDate(request.getInvoiceDate());
        invoiceRequest.setGstInvoice(estimate.isGstInvoice());
        invoiceRequest.setPaymentMode(request.getPaymentMode());
        invoiceRequest.setPaidAmount(request.getPaidAmount());
        invoiceRequest.setNotes(estimate.getNotes());

        List<InvoiceItemRequest> itemRequests = estimate.getItems().stream()
                .map(item -> {
                    InvoiceItemRequest ir = new InvoiceItemRequest();
                    ir.setProductId(item.getProduct() != null ? item.getProduct().getId() : null);
                    ir.setProductName(item.getProductName());
                    ir.setUnit(item.getUnit());
                    ir.setBarcode(item.getBarcode());
                    ir.setQuantity(item.getQuantity());
                    ir.setUnitPrice(item.getUnitPrice());
                    ir.setDiscountPercent(item.getDiscountPercent());
                    ir.setGstPercent(item.getGstPercent());
                    return ir;
                }).collect(Collectors.toList());
        invoiceRequest.setItems(itemRequests);

        InvoiceResponse invoiceResponse = createInvoice(shopId, invoiceRequest);
        estimate.setStatus("CONVERTED");
        estimate.setConvertedToInvoiceId(invoiceResponse.getId());
        estimateRepository.save(estimate);
        return invoiceResponse;
    }

    @Override
    @Transactional
    public void deleteEstimate(UUID shopId, UUID estimateId) {
        subscriptionGuard.requireActive(shopId);
        Estimate estimate = estimateRepository.findByIdAndShopIdAndDeletedFalse(estimateId, shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Estimate not found"));
        estimate.setDeleted(true);
        estimateRepository.save(estimate);
        auditService.log("ESTIMATE_DELETED", "Estimate", estimateId.toString(),
                "Deleted estimate " + estimate.getEstimateNumber());
    }

    // ── Helpers ──────────────────────────────────────────────────

    /**
     * A billed item typed in free-hand (no productId, i.e. not picked from the catalog) gets
     * added to the catalog so it's suggested next time — but only as a name/price/unit
     * placeholder: stock stays at 0 (nothing was actually received into inventory) and GST is
     * only carried over when this is a GST invoice, since a non-GST bill's line GST is meaningless.
     * A name that already exists in the catalog is left alone (not linked) — it wasn't picked
     * from the picker, so it may or may not be the same product; not a mistake worth guessing at.
     */
    private Set<UUID> addNewItemsToCatalog(UUID shopId, Shop shop, List<InvoiceItem> items, boolean gstInvoice) {
        Set<UUID> autoCreatedProductIds = new HashSet<>();
        for (InvoiceItem item : items) {
            if (item.getProduct() != null || !StringUtils.hasText(item.getProductName())) {
                continue;
            }
            if (productRepository.findByShopIdAndNameIgnoreCaseAndDeletedFalse(shopId, item.getProductName()).isPresent()) {
                continue;
            }
            Product product = productRepository.save(Product.builder()
                    .shop(shop)
                    .name(item.getProductName())
                    .unit(item.getUnit())
                    .purchasePrice(BigDecimal.ZERO)
                    .sellingPrice(item.getUnitPrice())
                    .gstPercentage(gstInvoice ? item.getGstPercent() : BigDecimal.ZERO)
                    .stock(BigDecimal.ZERO)
                    .active(true)
                    .build());
            item.setProduct(product);
            autoCreatedProductIds.add(product.getId());
        }
        return autoCreatedProductIds;
    }

    private List<InvoiceItem> buildInvoiceItems(List<InvoiceItemRequest> requests,
                                                 boolean gstInvoice, boolean interState) {
        List<InvoiceItem> items = new ArrayList<>();
        for (InvoiceItemRequest req : requests) {
            BigDecimal qty = req.getQuantity();
            BigDecimal price = req.getUnitPrice();
            BigDecimal discountPct = req.getDiscountPercent() != null
                    ? req.getDiscountPercent() : BigDecimal.ZERO;
            BigDecimal lineSubtotal = price.multiply(qty);
            BigDecimal discountAmt = lineSubtotal.multiply(discountPct)
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            BigDecimal taxable = lineSubtotal.subtract(discountAmt);

            BigDecimal gstPct = (gstInvoice && req.getGstPercent() != null)
                    ? req.getGstPercent() : BigDecimal.ZERO;
            BigDecimal gstAmt = taxable.multiply(gstPct)
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

            BigDecimal cgst, sgst, igst;
            if (interState) {
                // Inter-state supply: full amount as IGST
                cgst = BigDecimal.ZERO;
                sgst = BigDecimal.ZERO;
                igst = gstAmt;
            } else {
                // Intra-state supply: split equally into CGST + SGST
                BigDecimal halfGst = gstAmt.divide(TWO, 2, RoundingMode.HALF_UP);
                cgst = halfGst;
                sgst = halfGst;
                igst = BigDecimal.ZERO;
            }
            BigDecimal totalAmount = taxable.add(gstAmt);

            InvoiceItem item = InvoiceItem.builder()
                    .productName(req.getProductName())
                    .unit(req.getUnit())
                    .barcode(req.getBarcode())
                    .quantity(qty)
                    .unitPrice(price)
                    .discountPercent(discountPct)
                    .discountAmount(discountAmt)
                    .taxableAmount(taxable)
                    .gstPercent(gstPct)
                    .cgst(cgst).sgst(sgst).igst(igst)
                    .totalAmount(totalAmount)
                    .build();

            if (req.getProductId() != null) {
                item.setProduct(productRepository.getReferenceById(req.getProductId()));
            }
            items.add(item);
        }
        return items;
    }

    /**
     * Inter-state supply if the resolved place of supply differs from the shop's
     * home state. GST is not charged on invoices below without a place of supply
     * resolved (defaults to intra-state, i.e. CGST+SGST).
     */
    private boolean resolveInterState(Shop shop, Customer customer, String requestedPlaceOfSupply) {
        String shopState = shop.getState();
        if (shopState == null || shopState.isBlank()) return false;
        String placeOfSupply = (requestedPlaceOfSupply != null && !requestedPlaceOfSupply.isBlank())
                ? requestedPlaceOfSupply
                : (customer != null ? customer.getState() : null);
        if (placeOfSupply == null || placeOfSupply.isBlank()) return false;
        return !shopState.trim().equalsIgnoreCase(placeOfSupply.trim());
    }

    private String computeInvoiceStatus(BigDecimal paid, BigDecimal total, String paymentMode) {
        if ("CREDIT".equals(paymentMode) && paid.compareTo(BigDecimal.ZERO) == 0) return "ISSUED";
        if (paid.compareTo(BigDecimal.ZERO) == 0) return "ISSUED";
        if (paid.compareTo(total) >= 0) return "PAID";
        return "PARTIALLY_PAID";
    }

    private InvoiceResponse buildFullResponse(Invoice invoice) {
        InvoiceResponse response = billingMapper.toInvoiceResponse(invoice);
        if (invoice.getItems() != null) {
            response.setItems(invoice.getItems().stream()
                    .map(billingMapper::toItemResponse).collect(Collectors.toList()));
            response.setItemCount(invoice.getItems().size());
        }
        return response;
    }

    private EstimateResponse buildEstimateResponse(Estimate estimate) {
        EstimateResponse response = billingMapper.toEstimateResponse(estimate);
        if (estimate.getItems() != null) {
            response.setItems(estimate.getItems().stream()
                    .map(billingMapper::toEstimateItemResponse).collect(Collectors.toList()));
            response.setItemCount(estimate.getItems().size());
        }
        return response;
    }

    private void validatePaymentMode(String mode, Set<String> allowed) {
        if (!allowed.contains(mode)) {
            throw new BusinessException("Invalid payment mode: " + mode, "INVALID_PAYMENT_MODE");
        }
    }

    private Invoice findActiveInvoice(UUID shopId, UUID invoiceId) {
        return invoiceRepository.findByIdAndShopIdWithItems(invoiceId, shopId)
                .filter(i -> !i.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found"));
    }
}
