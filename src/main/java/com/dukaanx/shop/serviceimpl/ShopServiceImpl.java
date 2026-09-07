package com.dukaanx.shop.serviceimpl;

import com.dukaanx.audit.service.AuditService;
import com.dukaanx.common.exception.BusinessException;
import com.dukaanx.common.exception.DuplicateResourceException;
import com.dukaanx.common.exception.ResourceNotFoundException;
import com.dukaanx.common.response.PagedResponse;
import com.dukaanx.shop.dto.ShopResponse;
import com.dukaanx.shop.dto.ShopSummaryResponse;
import com.dukaanx.shop.dto.UpdateInvoiceSettingsRequest;
import com.dukaanx.shop.dto.UpdateShopRequest;
import com.dukaanx.shop.entity.Shop;
import com.dukaanx.shop.mapper.ShopMapper;
import com.dukaanx.shop.repository.ShopRepository;
import com.dukaanx.shop.service.ShopService;
import com.dukaanx.shop.specification.ShopSpecification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ShopServiceImpl implements ShopService {

    private final ShopRepository shopRepository;
    private final ShopMapper shopMapper;
    private final AuditService auditService;

    private static final List<String> ALLOWED_IMAGE_TYPES =
            List.of("image/jpeg", "image/png", "image/webp");
    private static final long MAX_LOGO_SIZE_BYTES = 2 * 1024 * 1024L;
    private static final String LOGO_UPLOAD_DIR = "uploads/logos/";

    @Override
    @Cacheable(value = "shops", key = "#shopId")
    @Transactional(readOnly = true)
    public ShopResponse getMyShop(UUID shopId) {
        Shop shop = findShopById(shopId);
        return shopMapper.toResponse(shop);
    }

    @Override
    @CacheEvict(value = "shops", key = "#shopId")
    @Transactional
    public ShopResponse updateShop(UUID shopId, UpdateShopRequest request) {
        Shop shop = findShopById(shopId);

        if (!shop.getMobile().equals(request.getMobile())
                && shopRepository.existsByMobile(request.getMobile())) {
            throw new DuplicateResourceException("Shop", "mobile", request.getMobile());
        }
        if (StringUtils.hasText(request.getGstNumber())
                && !request.getGstNumber().equals(shop.getGstNumber())
                && shopRepository.existsByGstNumber(request.getGstNumber())) {
            throw new DuplicateResourceException("Shop", "GST number", request.getGstNumber());
        }

        shopMapper.updateEntityFromRequest(request, shop);
        shop = shopRepository.save(shop);

        auditService.log("SHOP_UPDATED", "Shop", shopId.toString(),
                "Shop details updated for: " + shop.getShopName());
        log.info("Shop updated: {}", shopId);
        return shopMapper.toResponse(shop);
    }

    @Override
    @CacheEvict(value = "shops", key = "#shopId")
    @Transactional
    public ShopResponse updateInvoiceSettings(UUID shopId, UpdateInvoiceSettingsRequest request) {
        Shop shop = findShopById(shopId);
        shop.setInvoicePrefix(request.getInvoicePrefix().toUpperCase());
        shop = shopRepository.save(shop);

        auditService.log("INVOICE_SETTINGS_UPDATED", "Shop", shopId.toString(),
                "Invoice prefix changed to: " + request.getInvoicePrefix());
        return shopMapper.toResponse(shop);
    }

    @Override
    @CacheEvict(value = "shops", key = "#shopId")
    @Transactional
    public ShopResponse updateLoyaltySettings(UUID shopId, com.dukaanx.shop.dto.UpdateLoyaltySettingsRequest request) {
        Shop shop = findShopById(shopId);
        shop.setLoyaltyEnabled(request.isLoyaltyEnabled());
        shop.setLoyaltyRupeesPerPoint(request.getLoyaltyRupeesPerPoint());
        shop = shopRepository.save(shop);

        auditService.log("LOYALTY_SETTINGS_UPDATED", "Shop", shopId.toString(),
                "Loyalty points " + (request.isLoyaltyEnabled() ? "enabled" : "disabled")
                        + ", rate: ₹" + request.getLoyaltyRupeesPerPoint() + " per point");
        return shopMapper.toResponse(shop);
    }

    @Override
    @CacheEvict(value = "shops", key = "#shopId")
    @Transactional
    public String uploadLogo(UUID shopId, MultipartFile file) {
        Shop shop = findShopById(shopId);
        validateLogoFile(file);

        try {
            Path uploadPath = Paths.get(LOGO_UPLOAD_DIR);
            Files.createDirectories(uploadPath);

            String extension = getFileExtension(file.getOriginalFilename());
            String fileName = "shop_" + shopId + "_" + System.currentTimeMillis() + extension;
            Path filePath = uploadPath.resolve(fileName);
            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

            if (StringUtils.hasText(shop.getLogoUrl())) {
                deleteOldLogo(shop.getLogoUrl());
            }

            String logoUrl = "/" + LOGO_UPLOAD_DIR + fileName;
            shop.setLogoUrl(logoUrl);
            shopRepository.save(shop);

            auditService.log("LOGO_UPLOADED", "Shop", shopId.toString(), "Shop logo updated");
            log.info("Logo uploaded for shop: {}", shopId);
            return logoUrl;
        } catch (IOException ex) {
            log.error("Failed to upload logo for shop {}: {}", shopId, ex.getMessage());
            throw new BusinessException("Failed to upload logo. Please try again.", "LOGO_UPLOAD_FAILED");
        }
    }

    @Override
    @CacheEvict(value = "shops", key = "#shopId")
    @Transactional
    public void deleteLogo(UUID shopId) {
        Shop shop = findShopById(shopId);
        if (!StringUtils.hasText(shop.getLogoUrl())) {
            throw new BusinessException("No logo to delete", "NO_LOGO");
        }
        deleteOldLogo(shop.getLogoUrl());
        shop.setLogoUrl(null);
        shopRepository.save(shop);
        auditService.log("LOGO_DELETED", "Shop", shopId.toString(), "Shop logo removed");
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<ShopSummaryResponse> getAllShops(String status, String keyword,
                                                          Pageable pageable) {
        Specification<Shop> spec = Specification
                .where(ShopSpecification.notDeleted())
                .and(ShopSpecification.hasStatus(status))
                .and(ShopSpecification.searchByNameOrMobileOrEmail(keyword));

        Page<Shop> page = shopRepository.findAll(spec, pageable);
        List<ShopSummaryResponse> content = page.getContent().stream()
                .map(shopMapper::toSummaryResponse)
                .toList();
        return PagedResponse.of(page, content);
    }

    @Override
    @Transactional(readOnly = true)
    public ShopResponse getShopById(UUID shopId) {
        return shopMapper.toResponse(findShopById(shopId));
    }

    @Override
    @CacheEvict(value = "shops", key = "#shopId")
    @Transactional
    public void updateShopStatus(UUID shopId, String status) {
        Shop shop = findShopById(shopId);
        String previousStatus = shop.getStatus();
        shop.setStatus(status);
        shopRepository.save(shop);

        auditService.log("SHOP_STATUS_CHANGED", "Shop", shopId.toString(),
                String.format("Status changed from %s to %s", previousStatus, status));
        log.info("Shop {} status changed: {} -> {}", shopId, previousStatus, status);
    }

    @Override
    @Transactional
    public String generateNextInvoiceNumber(UUID shopId) {
        // Row-locked for the duration of this transaction so concurrent createInvoice
        // calls for the same shop (e.g. several offline bills syncing back-to-back at
        // reconnect) serialize instead of both reading the same counter value.
        Shop shop = shopRepository.findByIdForUpdate(shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Shop", "id", shopId));
        long nextCounter = shop.getInvoiceCounter() + 1;
        shop.setInvoiceCounter(nextCounter);
        shopRepository.save(shop);
        return String.format("%s-%05d", shop.getInvoicePrefix(), nextCounter);
    }

    @Override
    @Transactional
    public String generateNextEstimateNumber(UUID shopId) {
        Shop shop = findShopById(shopId);
        long nextCounter = shop.getEstimateCounter() + 1;
        shop.setEstimateCounter(nextCounter);
        shopRepository.save(shop);
        return String.format("EST-%05d", nextCounter);
    }

    @Override
    @Transactional(readOnly = true)
    public com.dukaanx.shop.entity.Shop getShopEntity(UUID shopId) {
        return findShopById(shopId);
    }

    private Shop findShopById(UUID shopId) {
        return shopRepository.findById(shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Shop", "id", shopId));
    }

    private void validateLogoFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Logo file is required", "EMPTY_FILE");
        }
        if (file.getSize() > MAX_LOGO_SIZE_BYTES) {
            throw new BusinessException("Logo size must not exceed 2MB", "FILE_TOO_LARGE");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_IMAGE_TYPES.contains(contentType)) {
            throw new BusinessException(
                    "Only JPEG, PNG, and WebP images are allowed", "INVALID_FILE_TYPE");
        }
    }

    private String getFileExtension(String filename) {
        if (filename == null || !filename.contains(".")) return ".jpg";
        return filename.substring(filename.lastIndexOf('.'));
    }

    private void deleteOldLogo(String logoUrl) {
        try {
            Path path = Paths.get(logoUrl.replaceFirst("^/", ""));
            Files.deleteIfExists(path);
        } catch (IOException ex) {
            log.warn("Could not delete old logo: {}", ex.getMessage());
        }
    }
}
