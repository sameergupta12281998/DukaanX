package com.dukaanx.admin.serviceimpl;

import com.dukaanx.admin.dto.AdminDashboardResponse;
import com.dukaanx.admin.dto.ShopAdminResponse;
import com.dukaanx.admin.dto.UpdateSubscriptionRequest;
import com.dukaanx.admin.service.AdminService;
import com.dukaanx.audit.service.AuditService;
import com.dukaanx.auth.repository.UserRepository;
import com.dukaanx.billing.repository.InvoiceRepository;
import com.dukaanx.common.exception.ResourceNotFoundException;
import com.dukaanx.common.response.PagedResponse;
import com.dukaanx.shop.entity.Shop;
import com.dukaanx.shop.repository.ShopRepository;
import com.dukaanx.subscription.entity.Subscription;
import com.dukaanx.subscription.entity.SubscriptionPlan;
import com.dukaanx.subscription.repository.SubscriptionPlanRepository;
import com.dukaanx.subscription.repository.SubscriptionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminServiceImpl implements AdminService {

    private final ShopRepository shopRepository;
    private final UserRepository userRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final SubscriptionPlanRepository planRepository;
    private final InvoiceRepository invoiceRepository;
    private final AuditService auditService;

    @Override
    public AdminDashboardResponse getDashboard() {
        long totalUsers = userRepository.count();
        long totalShops = shopRepository.count();
        long activeSubscriptions = subscriptionRepository.countByStatus("ACTIVE");
        long trialSubscriptions = subscriptionRepository.countByStatus("TRIAL");
        long expiredSubscriptions = subscriptionRepository.countByStatus("EXPIRED");
        BigDecimal revenue = subscriptionRepository.sumRevenueFromActiveSubscriptions();
        long totalInvoices = invoiceRepository.count();

        return AdminDashboardResponse.builder()
                .totalUsers(totalUsers).totalShops(totalShops)
                .activeSubscriptions(activeSubscriptions).trialSubscriptions(trialSubscriptions)
                .expiredSubscriptions(expiredSubscriptions).totalRevenue(revenue)
                .totalInvoicesAllShops(totalInvoices)
                .build();
    }

    @Override
    public PagedResponse<ShopAdminResponse> getAllShops(String keyword, Pageable pageable) {
        Page<Shop> page = shopRepository.findAllWithUserByKeyword(
                (keyword != null && !keyword.isBlank()) ? keyword.trim() : null, pageable);
        return PagedResponse.of(page, page.map(this::toAdminResponse).getContent());
    }

    @Override
    public ShopAdminResponse getShop(UUID shopId) {
        Shop shop = shopRepository.findByIdWithUser(shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Shop not found"));
        return toAdminResponse(shop);
    }

    @Override
    @Transactional
    public void updateShopSubscription(UUID shopId, UpdateSubscriptionRequest request) {
        Subscription subscription = subscriptionRepository.findByShopId(shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Subscription not found"));
        SubscriptionPlan plan = planRepository.findById(request.getPlanId())
                .orElseThrow(() -> new ResourceNotFoundException("Subscription plan not found"));
        subscription.setPlan(plan);
        subscription.setEndDate(request.getNewEndDate());
        subscription.setStatus("ACTIVE");
        subscriptionRepository.save(subscription);
        auditService.log("ADMIN_SUBSCRIPTION_UPDATED", "Subscription", subscription.getId().toString(),
                "Admin updated subscription for shop " + shopId + ": " + request.getReason());
    }

    @Override
    @Transactional
    public void deactivateShop(UUID shopId, String reason) {
        Subscription subscription = subscriptionRepository.findByShopId(shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Subscription not found"));
        subscription.setStatus("SUSPENDED");
        subscriptionRepository.save(subscription);
        auditService.log("ADMIN_SHOP_DEACTIVATED", "Shop", shopId.toString(),
                "Admin deactivated shop " + shopId + ": " + reason);
    }

    private ShopAdminResponse toAdminResponse(Shop shop) {
        String subStatus = subscriptionRepository.findByShopId(shop.getId())
                .map(Subscription::getStatus).orElse("NONE");
        String subPlan = subscriptionRepository.findByShopIdWithDetails(shop.getId())
                .map(s -> s.getPlan().getName()).orElse("NONE");
        return ShopAdminResponse.builder()
                .shopId(shop.getId()).shopName(shop.getShopName())
                .ownerName(shop.getOwnerName()).mobile(shop.getMobile())
                .email(shop.getEmail()).city(shop.getCity())
                .subscriptionStatus(subStatus).subscriptionPlan(subPlan)
                .createdAt(shop.getCreatedAt())
                .build();
    }
}
