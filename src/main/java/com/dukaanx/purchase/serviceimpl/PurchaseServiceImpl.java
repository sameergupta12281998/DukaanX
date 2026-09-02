package com.dukaanx.purchase.serviceimpl;

import com.dukaanx.audit.service.AuditService;
import com.dukaanx.common.exception.BusinessException;
import com.dukaanx.common.exception.DuplicateResourceException;
import com.dukaanx.common.exception.ResourceNotFoundException;
import com.dukaanx.common.response.PagedResponse;
import com.dukaanx.inventory.entity.ProductBatch;
import com.dukaanx.inventory.repository.ProductBatchRepository;
import com.dukaanx.inventory.repository.ProductRepository;
import com.dukaanx.inventory.service.InventoryService;
import com.dukaanx.purchase.dto.*;
import com.dukaanx.purchase.entity.Purchase;
import com.dukaanx.purchase.entity.PurchaseItem;
import com.dukaanx.purchase.entity.PurchaseReturn;
import com.dukaanx.purchase.entity.PurchaseReturnItem;
import com.dukaanx.purchase.entity.Supplier;
import com.dukaanx.purchase.mapper.PurchaseMapper;
import com.dukaanx.purchase.repository.PurchaseItemRepository;
import com.dukaanx.purchase.repository.PurchaseRepository;
import com.dukaanx.purchase.repository.PurchaseReturnRepository;
import com.dukaanx.purchase.repository.SupplierRepository;
import com.dukaanx.purchase.service.PurchaseService;
import com.dukaanx.shop.repository.ShopRepository;
import com.dukaanx.subscription.validator.SubscriptionGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PurchaseServiceImpl implements PurchaseService {

    private static final Set<String> PAYMENT_MODES =
            Set.of("CASH", "UPI", "CARD", "BANK_TRANSFER", "CHEQUE", "CREDIT");

    private final PurchaseRepository purchaseRepository;
    private final PurchaseItemRepository purchaseItemRepository;
    private final PurchaseReturnRepository purchaseReturnRepository;
    private final SupplierRepository supplierRepository;
    private final ShopRepository shopRepository;
    private final ProductRepository productRepository;
    private final ProductBatchRepository productBatchRepository;
    private final InventoryService inventoryService;
    private final PurchaseMapper purchaseMapper;
    private final AuditService auditService;
    private final SubscriptionGuard subscriptionGuard;

    // ── Supplier ─────────────────────────────────────────────────

    @Override
    public PagedResponse<SupplierResponse> getSuppliers(UUID shopId, String keyword,
                                                         Pageable pageable) {
        Page<Supplier> page = (keyword != null && !keyword.isBlank())
                ? supplierRepository.findByShopIdAndDeletedFalseAndNameContainingIgnoreCase(
                        shopId, keyword.trim(), pageable)
                : supplierRepository.findByShopIdAndDeletedFalse(shopId, pageable);
        return PagedResponse.of(page, page.map(purchaseMapper::toSupplierResponse).getContent());
    }

    @Override
    public SupplierResponse getSupplier(UUID shopId, UUID supplierId) {
        return purchaseMapper.toSupplierResponse(findSupplier(shopId, supplierId));
    }

    @Override
    @Transactional
    public SupplierResponse createSupplier(UUID shopId, SupplierRequest request) {
        subscriptionGuard.requireActive(shopId);
        if (request.getMobile() != null &&
                supplierRepository.existsByShopIdAndMobileAndDeletedFalse(
                        shopId, request.getMobile())) {
            throw new DuplicateResourceException(
                    "Supplier with mobile " + request.getMobile() + " already exists");
        }
        var shop = shopRepository.findById(shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Shop not found"));
        Supplier supplier = Supplier.builder()
                .shop(shop).name(request.getName().trim())
                .contactPerson(request.getContactPerson()).mobile(request.getMobile())
                .email(request.getEmail()).address(request.getAddress())
                .gstNumber(request.getGstNumber()).build();
        supplier = supplierRepository.save(supplier);
        auditService.log("SUPPLIER_CREATED", "Supplier", supplier.getId().toString(),
                "Created supplier: " + supplier.getName());
        return purchaseMapper.toSupplierResponse(supplier);
    }

    @Override
    @Transactional
    public SupplierResponse updateSupplier(UUID shopId, UUID supplierId, SupplierRequest request) {
        subscriptionGuard.requireActive(shopId);
        Supplier supplier = findSupplier(shopId, supplierId);
        if (request.getMobile() != null &&
                supplierRepository.existsByShopIdAndMobileAndIdNotAndDeletedFalse(
                        shopId, request.getMobile(), supplierId)) {
            throw new DuplicateResourceException("Mobile already used by another supplier");
        }
        purchaseMapper.updateSupplierFromRequest(request, supplier);
        supplier.setName(request.getName().trim());
        supplier = supplierRepository.save(supplier);
        auditService.log("SUPPLIER_UPDATED", "Supplier", supplierId.toString(),
                "Updated supplier: " + supplier.getName());
        return purchaseMapper.toSupplierResponse(supplier);
    }

    @Override
    @Transactional
    public void deleteSupplier(UUID shopId, UUID supplierId) {
        subscriptionGuard.requireActive(shopId);
        Supplier supplier = findSupplier(shopId, supplierId);
        if (supplier.getOutstandingPayable().compareTo(BigDecimal.ZERO) > 0) {
            throw new BusinessException(
                    "Cannot delete supplier with outstanding payable of ₹"
                            + supplier.getOutstandingPayable(), "OUTSTANDING_PAYABLE_EXISTS");
        }
        supplier.setDeleted(true);
        supplierRepository.save(supplier);
        auditService.log("SUPPLIER_DELETED", "Supplier", supplierId.toString(),
                "Deleted supplier: " + supplier.getName());
    }

    // ── Purchase ─────────────────────────────────────────────────

    @Override
    public PagedResponse<PurchaseSummaryResponse> getPurchases(UUID shopId, UUID supplierId,
            LocalDate startDate, LocalDate endDate, Pageable pageable) {
        Page<Purchase> page;
        if (supplierId != null) {
            page = purchaseRepository
                    .findByShopIdAndSupplierIdAndDeletedFalseOrderByPurchaseDateDesc(
                            shopId, supplierId, pageable);
        } else if (startDate != null && endDate != null) {
            page = purchaseRepository.findByShopIdAndDateRange(shopId, startDate, endDate, pageable);
        } else {
            page = purchaseRepository
                    .findByShopIdAndDeletedFalseOrderByPurchaseDateDesc(shopId, pageable);
        }
        return PagedResponse.of(page,
                page.map(purchaseMapper::toPurchaseSummaryResponse).getContent());
    }

    @Override
    public PurchaseResponse getPurchase(UUID shopId, UUID purchaseId) {
        Purchase purchase = purchaseRepository.findByIdAndShopIdWithItems(purchaseId, shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase not found"));
        return buildFullResponse(purchase);
    }

    @Override
    @Transactional
    public PurchaseResponse createPurchase(UUID shopId, PurchaseRequest request) {
        subscriptionGuard.requireActive(shopId);
        if (!PAYMENT_MODES.contains(request.getPaymentMode())) {
            throw new BusinessException("Invalid payment mode: " + request.getPaymentMode(),
                    "INVALID_PAYMENT_MODE");
        }
        var shop = shopRepository.findById(shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Shop not found"));

        Supplier supplier = null;
        String supplierName = request.getSupplierName();
        String supplierMobile = request.getSupplierMobile();
        if (request.getSupplierId() != null) {
            supplier = findSupplier(shopId, request.getSupplierId());
            supplierName = supplier.getName();
            supplierMobile = supplier.getMobile();
        }

        String purchaseNumber = generatePurchaseNumber(shopId);
        List<PurchaseItem> items = buildItems(request.getItems());

        BigDecimal subtotal = items.stream().map(i -> i.getUnitPrice().multiply(i.getQuantity()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalGst = items.stream().map(PurchaseItem::getGstAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal grandTotal = subtotal.add(totalGst);
        BigDecimal paidAmount = request.getPaidAmount().min(grandTotal);
        BigDecimal balanceAmount = grandTotal.subtract(paidAmount);

        Purchase purchase = Purchase.builder()
                .shop(shop).supplier(supplier)
                .purchaseNumber(purchaseNumber)
                .purchaseDate(request.getPurchaseDate())
                .supplierName(supplierName).supplierMobile(supplierMobile)
                .subtotal(subtotal).totalGst(totalGst).grandTotal(grandTotal)
                .paidAmount(paidAmount).balanceAmount(balanceAmount)
                .paymentMode(request.getPaymentMode())
                .status("CONFIRMED").notes(request.getNotes())
                .build();

        for (PurchaseItem item : items) {
            item.setPurchase(purchase);
        }
        purchase.getItems().addAll(items);
        purchase = purchaseRepository.save(purchase);

        // Increase stock for each product
        for (PurchaseItem item : items) {
            if (item.getProduct() != null) {
                inventoryService.addStock(shopId, item.getProduct().getId(),
                        item.getQuantity(), "PURCHASE", purchase.getId());

                if (item.getExpiryDate() != null) {
                    productBatchRepository.save(ProductBatch.builder()
                            .shopId(shopId)
                            .product(item.getProduct())
                            .batchNumber(item.getBatchNumber())
                            .expiryDate(item.getExpiryDate())
                            .quantity(item.getQuantity())
                            .purchaseId(purchase.getId())
                            .build());
                }
            }
        }

        // Update supplier payable if credit
        if (supplier != null && balanceAmount.compareTo(BigDecimal.ZERO) > 0) {
            supplier.setOutstandingPayable(supplier.getOutstandingPayable().add(balanceAmount));
            supplierRepository.save(supplier);
        }

        auditService.log("PURCHASE_CREATED", "Purchase", purchase.getId().toString(),
                "Created purchase " + purchaseNumber + " for ₹" + grandTotal);
        return buildFullResponse(purchase);
    }

    @Override
    @Transactional
    public void deletePurchase(UUID shopId, UUID purchaseId, String reason) {
        subscriptionGuard.requireActive(shopId);
        Purchase purchase = purchaseRepository.findByIdAndShopIdWithItems(purchaseId, shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase not found"));
        if (purchase.isDeleted()) throw new BusinessException("Purchase already deleted",
                "ALREADY_DELETED");

        // Reverse stock
        for (PurchaseItem item : purchase.getItems()) {
            if (item.getProduct() != null) {
                inventoryService.reduceStock(shopId, item.getProduct().getId(),
                        item.getQuantity(), "PURCHASE_DELETE", purchase.getId());
            }
        }

        purchase.setDeleted(true);
        purchase.setNotes(purchase.getNotes() != null
                ? purchase.getNotes() + " | Deleted: " + reason : "Deleted: " + reason);
        purchaseRepository.save(purchase);
        auditService.log("PURCHASE_DELETED", "Purchase", purchaseId.toString(),
                "Deleted purchase " + purchase.getPurchaseNumber() + ": " + reason);
    }

    // ── Purchase Return ─────────────────────────────────────────

    @Override
    @Transactional
    public PurchaseReturnResponse createPurchaseReturn(UUID shopId, UUID purchaseId,
                                                         PurchaseReturnRequest request) {
        subscriptionGuard.requireActive(shopId);
        Purchase purchase = purchaseRepository.findByIdAndShopIdWithItems(purchaseId, shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase not found"));
        if (purchase.isDeleted()) {
            throw new BusinessException("Cannot return items from a deleted purchase",
                    "PURCHASE_DELETED");
        }

        List<PurchaseReturnItem> returnItems = new ArrayList<>();
        for (PurchaseReturnItemRequest itemReq : request.getItems()) {
            PurchaseItem purchaseItem = purchaseItemRepository
                    .findByIdAndPurchaseIdAndShopId(itemReq.getPurchaseItemId(), purchaseId, shopId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Purchase item not found: " + itemReq.getPurchaseItemId()));

            BigDecimal alreadyReturned = purchaseReturnRepository
                    .sumReturnedQuantityByPurchaseItem(shopId, purchaseItem.getId());
            BigDecimal availableToReturn = purchaseItem.getQuantity().subtract(alreadyReturned);
            if (itemReq.getQuantity().compareTo(availableToReturn) > 0) {
                throw new BusinessException(
                        "Return quantity " + itemReq.getQuantity() + " exceeds available quantity "
                                + availableToReturn + " for " + purchaseItem.getProductName(),
                        "RETURN_QUANTITY_EXCEEDS_PURCHASED");
            }

            BigDecimal gstAmt = purchaseItem.getGstPercent().compareTo(BigDecimal.ZERO) > 0
                    ? purchaseItem.getUnitPrice().multiply(itemReq.getQuantity())
                            .multiply(purchaseItem.getGstPercent())
                            .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;
            BigDecimal lineTotal = purchaseItem.getUnitPrice().multiply(itemReq.getQuantity())
                    .add(gstAmt);

            PurchaseReturnItem returnItem = PurchaseReturnItem.builder()
                    .purchaseItem(purchaseItem)
                    .product(purchaseItem.getProduct())
                    .productName(purchaseItem.getProductName())
                    .unit(purchaseItem.getUnit())
                    .quantity(itemReq.getQuantity())
                    .unitPrice(purchaseItem.getUnitPrice())
                    .gstPercent(purchaseItem.getGstPercent())
                    .gstAmount(gstAmt)
                    .totalAmount(lineTotal)
                    .build();
            returnItems.add(returnItem);
        }

        BigDecimal subtotal = returnItems.stream()
                .map(i -> i.getUnitPrice().multiply(i.getQuantity()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalGst = returnItems.stream().map(PurchaseReturnItem::getGstAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal grandTotal = subtotal.add(totalGst);

        PurchaseReturn purchaseReturn = PurchaseReturn.builder()
                .shop(purchase.getShop())
                .purchase(purchase)
                .supplier(purchase.getSupplier())
                .returnNumber(generateReturnNumber(shopId))
                .returnDate(request.getReturnDate())
                .supplierName(purchase.getSupplierName())
                .reason(request.getReason())
                .subtotal(subtotal).totalGst(totalGst).grandTotal(grandTotal)
                .build();

        for (PurchaseReturnItem item : returnItems) {
            item.setPurchaseReturn(purchaseReturn);
        }
        purchaseReturn.getItems().addAll(returnItems);
        purchaseReturn = purchaseReturnRepository.save(purchaseReturn);

        // Reverse stock for returned quantities
        for (PurchaseReturnItem item : returnItems) {
            if (item.getProduct() != null) {
                inventoryService.reduceStock(shopId, item.getProduct().getId(),
                        item.getQuantity(), "PURCHASE_RETURN", purchaseReturn.getId());
            }
        }

        // Reduce supplier payable by the returned amount
        Supplier supplier = purchase.getSupplier();
        if (supplier != null) {
            supplier.setOutstandingPayable(
                    supplier.getOutstandingPayable().subtract(grandTotal).max(BigDecimal.ZERO));
            supplierRepository.save(supplier);
        }

        auditService.log("PURCHASE_RETURN_CREATED", "PurchaseReturn",
                purchaseReturn.getId().toString(),
                "Created return " + purchaseReturn.getReturnNumber() + " for purchase "
                        + purchase.getPurchaseNumber() + " — ₹" + grandTotal);
        return buildFullReturnResponse(purchaseReturn);
    }

    @Override
    public PurchaseReturnResponse getPurchaseReturn(UUID shopId, UUID returnId) {
        PurchaseReturn purchaseReturn = purchaseReturnRepository
                .findByIdAndShopIdWithItems(returnId, shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase return not found"));
        return buildFullReturnResponse(purchaseReturn);
    }

    @Override
    public PagedResponse<PurchaseReturnResponse> getPurchaseReturns(UUID shopId, Pageable pageable) {
        Page<PurchaseReturn> page = purchaseReturnRepository
                .findByShopIdAndDeletedFalseOrderByReturnDateDesc(shopId, pageable);
        return PagedResponse.of(page, page.stream()
                .map(this::buildFullReturnResponse).collect(Collectors.toList()));
    }

    private PurchaseReturnResponse buildFullReturnResponse(PurchaseReturn purchaseReturn) {
        PurchaseReturnResponse response = purchaseMapper.toPurchaseReturnResponse(purchaseReturn);
        if (purchaseReturn.getItems() != null) {
            response.setItems(purchaseReturn.getItems().stream()
                    .map(purchaseMapper::toReturnItemResponse).collect(Collectors.toList()));
            response.setItemCount(purchaseReturn.getItems().size());
        }
        return response;
    }

    private String generateReturnNumber(UUID shopId) {
        long count = purchaseReturnRepository.countByShopId(shopId) + 1;
        return String.format("RET-%05d", count);
    }

    // ── Helpers ──────────────────────────────────────────────────

    private List<PurchaseItem> buildItems(List<PurchaseItemRequest> requests) {
        List<PurchaseItem> items = new ArrayList<>();
        for (PurchaseItemRequest req : requests) {
            BigDecimal gstPct = req.getGstPercent() != null ? req.getGstPercent() : BigDecimal.ZERO;
            BigDecimal lineTotal = req.getUnitPrice().multiply(req.getQuantity());
            BigDecimal gstAmt = lineTotal.multiply(gstPct)
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

            PurchaseItem item = PurchaseItem.builder()
                    .productName(req.getProductName()).unit(req.getUnit())
                    .quantity(req.getQuantity()).unitPrice(req.getUnitPrice())
                    .gstPercent(gstPct).gstAmount(gstAmt)
                    .totalAmount(lineTotal.add(gstAmt))
                    .batchNumber(req.getBatchNumber()).expiryDate(req.getExpiryDate())
                    .build();
            if (req.getProductId() != null) {
                item.setProduct(productRepository.getReferenceById(req.getProductId()));
            }
            items.add(item);
        }
        return items;
    }

    private String generatePurchaseNumber(UUID shopId) {
        long count = purchaseRepository.count() + 1;
        return String.format("PUR-%05d", count);
    }

    private PurchaseResponse buildFullResponse(Purchase purchase) {
        PurchaseResponse response = purchaseMapper.toPurchaseResponse(purchase);
        if (purchase.getItems() != null) {
            response.setItems(purchase.getItems().stream()
                    .map(purchaseMapper::toItemResponse).collect(Collectors.toList()));
            response.setItemCount(purchase.getItems().size());
        }
        return response;
    }

    private Supplier findSupplier(UUID shopId, UUID supplierId) {
        return supplierRepository.findByIdAndShopIdAndDeletedFalse(supplierId, shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found"));
    }
}
