package com.dukaanx.inventory.serviceimpl;

import com.dukaanx.audit.service.AuditService;
import com.dukaanx.common.exception.BusinessException;
import com.dukaanx.common.exception.DuplicateResourceException;
import com.dukaanx.common.exception.ResourceNotFoundException;
import com.dukaanx.common.response.PagedResponse;
import com.dukaanx.inventory.dto.*;
import com.dukaanx.inventory.entity.Brand;
import com.dukaanx.inventory.entity.Category;
import com.dukaanx.inventory.entity.Product;
import com.dukaanx.inventory.entity.StockHistory;
import com.dukaanx.inventory.mapper.InventoryMapper;
import com.dukaanx.inventory.repository.*;
import com.dukaanx.inventory.service.InventoryService;
import com.dukaanx.inventory.specification.ProductSpecification;
import com.dukaanx.shop.entity.Shop;
import com.dukaanx.shop.repository.ShopRepository;
import com.dukaanx.subscription.validator.SubscriptionGuard;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryServiceImpl implements InventoryService {

    private final CategoryRepository categoryRepository;
    private final BrandRepository brandRepository;
    private final ProductRepository productRepository;
    private final StockHistoryRepository stockHistoryRepository;
    private final ProductBatchRepository productBatchRepository;
    private final ShopRepository shopRepository;
    private final InventoryMapper inventoryMapper;
    private final AuditService auditService;
    private final SubscriptionGuard subscriptionGuard;

    private static final String IMAGE_UPLOAD_DIR = "uploads/products/";
    private static final List<String> ALLOWED_IMAGE_TYPES =
            List.of("image/jpeg", "image/png", "image/webp");
    private static final long MAX_IMAGE_SIZE = 2 * 1024 * 1024L;

    private static final Set<String> VALID_ADJUSTMENT_TYPES =
            Set.of("ADD", "REMOVE", "DAMAGE", "RETURN", "OPENING");

    // ── Categories ───────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public List<CategoryResponse> getCategories(UUID shopId) {
        return categoryRepository.findByShopIdAndDeletedFalseOrderByNameAsc(shopId)
                .stream().map(inventoryMapper::toCategoryResponse).toList();
    }

    @Override
    @Transactional
    public CategoryResponse createCategory(UUID shopId, CategoryRequest request) {
        subscriptionGuard.requireActive(shopId);
        if (categoryRepository.existsByShopIdAndNameIgnoreCaseAndDeletedFalse(
                shopId, request.getName())) {
            throw new DuplicateResourceException("Category", "name", request.getName());
        }
        Shop shop = findShop(shopId);
        Category category = Category.builder()
                .shop(shop)
                .name(request.getName().trim())
                .description(request.getDescription())
                .build();
        category = categoryRepository.save(category);
        auditService.log("CATEGORY_CREATED", "Category", category.getId().toString(),
                "Category created: " + category.getName());
        return inventoryMapper.toCategoryResponse(category);
    }

    @Override
    @Transactional
    public CategoryResponse updateCategory(UUID shopId, UUID categoryId, CategoryRequest request) {
        subscriptionGuard.requireActive(shopId);
        Category category = findCategory(shopId, categoryId);
        if (categoryRepository.existsByShopIdAndNameIgnoreCaseAndDeletedFalseAndIdNot(
                shopId, request.getName(), categoryId)) {
            throw new DuplicateResourceException("Category", "name", request.getName());
        }
        category.setName(request.getName().trim());
        category.setDescription(request.getDescription());
        return inventoryMapper.toCategoryResponse(categoryRepository.save(category));
    }

    @Override
    @Transactional
    public void deleteCategory(UUID shopId, UUID categoryId) {
        subscriptionGuard.requireActive(shopId);
        Category category = findCategory(shopId, categoryId);
        category.setDeleted(true);
        categoryRepository.save(category);
        auditService.log("CATEGORY_DELETED", "Category", categoryId.toString(),
                "Category deleted: " + category.getName());
    }

    // ── Brands ───────────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public List<BrandResponse> getBrands(UUID shopId) {
        return brandRepository.findByShopIdAndDeletedFalseOrderByNameAsc(shopId)
                .stream().map(inventoryMapper::toBrandResponse).toList();
    }

    @Override
    @Transactional
    public BrandResponse createBrand(UUID shopId, BrandRequest request) {
        subscriptionGuard.requireActive(shopId);
        if (brandRepository.existsByShopIdAndNameIgnoreCaseAndDeletedFalse(
                shopId, request.getName())) {
            throw new DuplicateResourceException("Brand", "name", request.getName());
        }
        Shop shop = findShop(shopId);
        Brand brand = Brand.builder().shop(shop).name(request.getName().trim()).build();
        brand = brandRepository.save(brand);
        auditService.log("BRAND_CREATED", "Brand", brand.getId().toString(),
                "Brand created: " + brand.getName());
        return inventoryMapper.toBrandResponse(brand);
    }

    @Override
    @Transactional
    public BrandResponse updateBrand(UUID shopId, UUID brandId, BrandRequest request) {
        subscriptionGuard.requireActive(shopId);
        Brand brand = findBrand(shopId, brandId);
        if (brandRepository.existsByShopIdAndNameIgnoreCaseAndDeletedFalseAndIdNot(
                shopId, request.getName(), brandId)) {
            throw new DuplicateResourceException("Brand", "name", request.getName());
        }
        brand.setName(request.getName().trim());
        return inventoryMapper.toBrandResponse(brandRepository.save(brand));
    }

    @Override
    @Transactional
    public void deleteBrand(UUID shopId, UUID brandId) {
        subscriptionGuard.requireActive(shopId);
        Brand brand = findBrand(shopId, brandId);
        brand.setDeleted(true);
        brandRepository.save(brand);
        auditService.log("BRAND_DELETED", "Brand", brandId.toString(),
                "Brand deleted: " + brand.getName());
    }

    // ── Products ─────────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<ProductResponse> getProducts(UUID shopId, UUID categoryId, UUID brandId,
                                                       Boolean active, String keyword,
                                                       Pageable pageable) {
        Page<Product> page = productRepository.findAll(
                ProductSpecification.forShop(shopId, categoryId, brandId, active, keyword),
                pageable);
        List<ProductResponse> content = page.getContent().stream()
                .map(inventoryMapper::toProductResponse).toList();
        return PagedResponse.of(page, content);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse getProduct(UUID shopId, UUID productId) {
        return inventoryMapper.toProductResponse(findProduct(shopId, productId));
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse getProductByBarcode(UUID shopId, String barcode) {
        Product product = productRepository.findByShopIdAndBarcodeAndDeletedFalse(shopId, barcode)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Product", "barcode", barcode));
        return inventoryMapper.toProductResponse(product);
    }

    @Override
    @Transactional
    public ProductResponse createProduct(UUID shopId, ProductRequest request) {
        subscriptionGuard.requireActive(shopId);
        validateUniqueBarcode(shopId, request.getBarcode(), null);
        validateUniqueSku(shopId, request.getSku(), null);

        Shop shop = findShop(shopId);
        Category category = resolveCategory(shopId, request.getCategoryId());
        Brand brand = resolveBrand(shopId, request.getBrandId());

        BigDecimal openingStock = request.getOpeningStock() != null
                ? request.getOpeningStock() : BigDecimal.ZERO;

        Product product = Product.builder()
                .shop(shop)
                .category(category)
                .brand(brand)
                .name(request.getName())
                .description(request.getDescription())
                .sku(request.getSku())
                .barcode(request.getBarcode())
                .purchasePrice(request.getPurchasePrice())
                .sellingPrice(request.getSellingPrice())
                .mrp(request.getMrp())
                .gstPercentage(request.getGstPercentage() != null
                        ? request.getGstPercentage() : BigDecimal.ZERO)
                .hsnCode(request.getHsnCode())
                .unit(request.getUnit())
                .stock(openingStock)
                .lowStockAlert(request.getLowStockAlert() != null
                        ? request.getLowStockAlert() : BigDecimal.valueOf(5))
                .active(true)
                .build();
        product = productRepository.save(product);

        if (openingStock.compareTo(BigDecimal.ZERO) > 0) {
            recordStock(product, shopId, "OPENING", openingStock,
                    BigDecimal.ZERO, openingStock, null, null, "Opening stock");
        }

        auditService.log("PRODUCT_CREATED", "Product", product.getId().toString(),
                "Product created: " + product.getName());
        return inventoryMapper.toProductResponse(product);
    }

    @Override
    @Transactional
    public ProductResponse updateProduct(UUID shopId, UUID productId, ProductRequest request) {
        subscriptionGuard.requireActive(shopId);
        Product product = findProduct(shopId, productId);
        validateUniqueBarcode(shopId, request.getBarcode(), productId);
        validateUniqueSku(shopId, request.getSku(), productId);

        product.setCategory(resolveCategory(shopId, request.getCategoryId()));
        product.setBrand(resolveBrand(shopId, request.getBrandId()));
        inventoryMapper.updateProductFromRequest(request, product);

        product = productRepository.save(product);
        auditService.log("PRODUCT_UPDATED", "Product", productId.toString(),
                "Product updated: " + product.getName());
        return inventoryMapper.toProductResponse(product);
    }

    @Override
    @Transactional
    public void deleteProduct(UUID shopId, UUID productId) {
        subscriptionGuard.requireActive(shopId);
        Product product = findProduct(shopId, productId);
        product.setDeleted(true);
        productRepository.save(product);
        auditService.log("PRODUCT_DELETED", "Product", productId.toString(),
                "Product deleted: " + product.getName());
    }

    @Override
    @Transactional
    public String uploadProductImage(UUID shopId, UUID productId, MultipartFile file) {
        Product product = findProduct(shopId, productId);
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Image file is required", "EMPTY_FILE");
        }
        if (file.getSize() > MAX_IMAGE_SIZE) {
            throw new BusinessException("Image size must not exceed 2MB", "FILE_TOO_LARGE");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_IMAGE_TYPES.contains(contentType)) {
            throw new BusinessException("Only JPEG, PNG, and WebP images are allowed", "INVALID_FILE_TYPE");
        }
        try {
            Path uploadPath = Paths.get(IMAGE_UPLOAD_DIR);
            Files.createDirectories(uploadPath);
            String ext = getExtension(file.getOriginalFilename());
            String fileName = "product_" + productId + "_" + System.currentTimeMillis() + ext;
            Path filePath = uploadPath.resolve(fileName);
            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);
            String imageUrl = "/" + IMAGE_UPLOAD_DIR + fileName;
            product.setImageUrl(imageUrl);
            productRepository.save(product);
            return imageUrl;
        } catch (IOException ex) {
            throw new BusinessException("Failed to upload image. Please try again.", "IMAGE_UPLOAD_FAILED");
        }
    }

    // ── Stock ────────────────────────────────────────────────────

    @Override
    @Transactional
    public ProductResponse adjustStock(UUID shopId, UUID productId,
                                        StockAdjustmentRequest request) {
        subscriptionGuard.requireActive(shopId);
        if (!VALID_ADJUSTMENT_TYPES.contains(request.getType().toUpperCase())) {
            throw new BusinessException(
                    "Invalid adjustment type. Allowed: ADD, REMOVE, DAMAGE, RETURN, OPENING",
                    "INVALID_ADJUSTMENT_TYPE");
        }
        Product product = findProduct(shopId, productId);
        BigDecimal before = product.getStock();
        String type = request.getType().toUpperCase();

        if (Set.of("ADD", "RETURN", "OPENING").contains(type)) {
            product.setStock(before.add(request.getQuantity()));
        } else {
            if (before.compareTo(request.getQuantity()) < 0) {
                throw new BusinessException(
                        "Insufficient stock. Available: " + before, "INSUFFICIENT_STOCK");
            }
            product.setStock(before.subtract(request.getQuantity()));
        }

        product = productRepository.save(product);
        recordStock(product, shopId, type, request.getQuantity(),
                before, product.getStock(), null, null, request.getNote());

        auditService.log("STOCK_ADJUSTED", "Product", productId.toString(),
                String.format("Stock %s by %s. Before: %s, After: %s",
                        type, request.getQuantity(), before, product.getStock()));
        return inventoryMapper.toProductResponse(product);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<StockHistoryResponse> getStockHistory(UUID shopId, UUID productId,
                                                                Pageable pageable) {
        findProduct(shopId, productId);
        Page<StockHistory> page = stockHistoryRepository
                .findByProductIdOrderByCreatedAtDesc(productId, pageable);
        List<StockHistoryResponse> content = page.getContent().stream()
                .map(inventoryMapper::toStockHistoryResponse).toList();
        return PagedResponse.of(page, content);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponse> getLowStockProducts(UUID shopId) {
        return productRepository.findLowStockProducts(shopId).stream()
                .map(inventoryMapper::toProductResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ExpiringBatchResponse> getExpiringBatches(UUID shopId, int daysAhead) {
        java.time.LocalDate cutoff = java.time.LocalDate.now().plusDays(daysAhead);
        return productBatchRepository.findExpiringByShopId(shopId, cutoff).stream()
                .map(b -> ExpiringBatchResponse.builder()
                        .batchId(b.getId())
                        .productId(b.getProduct().getId())
                        .productName(b.getProduct().getName())
                        .batchNumber(b.getBatchNumber())
                        .expiryDate(b.getExpiryDate())
                        .quantity(b.getQuantity())
                        .daysRemaining(java.time.temporal.ChronoUnit.DAYS.between(
                                java.time.LocalDate.now(), b.getExpiryDate()))
                        .build())
                .toList();
    }

    @Override
    @Transactional
    public void reduceStock(UUID shopId, UUID productId, BigDecimal quantity,
                             String referenceType, UUID referenceId) {
        Product product = findProduct(shopId, productId);
        BigDecimal before = product.getStock();
        if (before.compareTo(quantity) < 0) {
            throw new BusinessException(
                    "Insufficient stock for product: " + product.getName()
                            + ". Available: " + before, "INSUFFICIENT_STOCK");
        }
        int updated = productRepository.decreaseStock(productId, quantity);
        if (updated == 0) {
            throw new BusinessException("Stock update failed for: " + product.getName(),
                    "STOCK_UPDATE_FAILED");
        }
        product.setStock(before.subtract(quantity));
        recordStock(product, shopId, "SALE", quantity, before,
                product.getStock(), referenceType, referenceId, null);
    }

    @Override
    @Transactional
    public void restoreStock(UUID shopId, UUID productId, BigDecimal quantity,
                              String referenceType, UUID referenceId) {
        Product product = findProduct(shopId, productId);
        BigDecimal before = product.getStock();
        productRepository.increaseStock(productId, quantity);
        product.setStock(before.add(quantity));
        recordStock(product, shopId, "RETURN", quantity, before,
                product.getStock(), referenceType, referenceId, "Stock restored");
    }

    @Override
    @Transactional
    public void addStock(UUID shopId, UUID productId, BigDecimal quantity,
                          String referenceType, UUID referenceId) {
        Product product = findProduct(shopId, productId);
        BigDecimal before = product.getStock();
        productRepository.increaseStock(productId, quantity);
        product.setStock(before.add(quantity));
        recordStock(product, shopId, "PURCHASE", quantity, before,
                product.getStock(), referenceType, referenceId, null);
    }

    // ── Private helpers ──────────────────────────────────────────

    private Shop findShop(UUID shopId) {
        return shopRepository.findById(shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Shop", "id", shopId));
    }

    private Product findProduct(UUID shopId, UUID productId) {
        return productRepository.findByIdAndShopIdAndDeletedFalse(productId, shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", productId));
    }

    private Category findCategory(UUID shopId, UUID categoryId) {
        return categoryRepository.findById(categoryId)
                .filter(c -> c.getShop().getId().equals(shopId) && !c.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Category", "id", categoryId));
    }

    private Brand findBrand(UUID shopId, UUID brandId) {
        return brandRepository.findById(brandId)
                .filter(b -> b.getShop().getId().equals(shopId) && !b.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Brand", "id", brandId));
    }

    private Category resolveCategory(UUID shopId, UUID categoryId) {
        if (categoryId == null) return null;
        return findCategory(shopId, categoryId);
    }

    private Brand resolveBrand(UUID shopId, UUID brandId) {
        if (brandId == null) return null;
        return findBrand(shopId, brandId);
    }

    private void validateUniqueBarcode(UUID shopId, String barcode, UUID excludeId) {
        if (!StringUtils.hasText(barcode)) return;
        boolean exists = excludeId == null
                ? productRepository.existsByShopIdAndBarcodeAndDeletedFalse(shopId, barcode)
                : productRepository.existsByShopIdAndBarcodeAndDeletedFalseAndIdNot(shopId, barcode, excludeId);
        if (exists) throw new DuplicateResourceException("Product", "barcode", barcode);
    }

    private void validateUniqueSku(UUID shopId, String sku, UUID excludeId) {
        if (!StringUtils.hasText(sku)) return;
        boolean exists = excludeId == null
                ? productRepository.existsByShopIdAndSkuAndDeletedFalse(shopId, sku)
                : productRepository.existsByShopIdAndSkuAndDeletedFalseAndIdNot(shopId, sku, excludeId);
        if (exists) throw new DuplicateResourceException("Product", "SKU", sku);
    }

    private void recordStock(Product product, UUID shopId, String type, BigDecimal quantity,
                               BigDecimal before, BigDecimal after,
                               String referenceType, UUID referenceId, String note) {
        StockHistory history = StockHistory.builder()
                .shopId(shopId)
                .product(product)
                .type(type)
                .quantity(quantity)
                .stockBefore(before)
                .stockAfter(after)
                .referenceType(referenceType)
                .referenceId(referenceId)
                .note(note)
                .build();
        stockHistoryRepository.save(history);
    }

    private String getExtension(String filename) {
        if (filename == null || !filename.contains(".")) return ".jpg";
        return filename.substring(filename.lastIndexOf('.'));
    }
}
