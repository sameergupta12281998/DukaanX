package com.dukaanx.admin.service;

import com.dukaanx.admin.dto.AdminDashboardResponse;
import com.dukaanx.admin.dto.ShopAdminResponse;
import com.dukaanx.admin.dto.UpdateSubscriptionRequest;
import com.dukaanx.common.response.PagedResponse;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface AdminService {

    AdminDashboardResponse getDashboard();

    PagedResponse<ShopAdminResponse> getAllShops(String keyword, Pageable pageable);

    ShopAdminResponse getShop(UUID shopId);

    void updateShopSubscription(UUID shopId, UpdateSubscriptionRequest request);

    void deactivateShop(UUID shopId, String reason);
}
