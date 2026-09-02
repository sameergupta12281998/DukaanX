package com.dukaanx.shop.service;

import com.dukaanx.common.response.PagedResponse;
import com.dukaanx.shop.dto.ShopResponse;
import com.dukaanx.shop.dto.ShopSummaryResponse;
import com.dukaanx.shop.dto.UpdateInvoiceSettingsRequest;
import com.dukaanx.shop.dto.UpdateShopRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

public interface ShopService {

    ShopResponse getMyShop(UUID shopId);

    ShopResponse updateShop(UUID shopId, UpdateShopRequest request);

    ShopResponse updateInvoiceSettings(UUID shopId, UpdateInvoiceSettingsRequest request);

    ShopResponse updateLoyaltySettings(UUID shopId, com.dukaanx.shop.dto.UpdateLoyaltySettingsRequest request);

    String uploadLogo(UUID shopId, MultipartFile file);

    void deleteLogo(UUID shopId);

    PagedResponse<ShopSummaryResponse> getAllShops(String status, String keyword, Pageable pageable);

    ShopResponse getShopById(UUID shopId);

    void updateShopStatus(UUID shopId, String status);

    String generateNextInvoiceNumber(UUID shopId);

    String generateNextEstimateNumber(UUID shopId);

    com.dukaanx.shop.entity.Shop getShopEntity(UUID shopId);
}
