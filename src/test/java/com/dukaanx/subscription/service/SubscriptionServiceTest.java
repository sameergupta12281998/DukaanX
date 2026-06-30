package com.dukaanx.subscription.service;

import com.dukaanx.audit.service.AuditService;
import com.dukaanx.common.exception.BusinessException;
import com.dukaanx.shop.entity.Shop;
import com.dukaanx.shop.repository.ShopRepository;
import com.dukaanx.subscription.dto.RenewSubscriptionRequest;
import com.dukaanx.subscription.entity.Subscription;
import com.dukaanx.subscription.entity.SubscriptionPlan;
import com.dukaanx.subscription.mapper.SubscriptionMapper;
import com.dukaanx.subscription.repository.SubscriptionPlanRepository;
import com.dukaanx.subscription.repository.SubscriptionRepository;
import com.dukaanx.subscription.serviceimpl.SubscriptionServiceImpl;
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
@DisplayName("SubscriptionService Unit Tests")
class SubscriptionServiceTest {

    @Mock private SubscriptionRepository subscriptionRepository;
    @Mock private SubscriptionPlanRepository planRepository;
    @Mock private ShopRepository shopRepository;
    @Mock private SubscriptionMapper subscriptionMapper;
    @Mock private AuditService auditService;

    @InjectMocks private SubscriptionServiceImpl subscriptionService;

    private SubscriptionPlan buildPlan(UUID id, String name) {
        return SubscriptionPlan.builder()
                .id(id).name(name).price(BigDecimal.valueOf(49))
                .currency("INR").durationDays(30).active(true).build();
    }

    private Subscription buildActiveSubscription(UUID shopId) {
        Shop shop = Shop.builder().id(shopId).build();
        return Subscription.builder()
                .id(UUID.randomUUID()).shop(shop)
                .plan(buildPlan(UUID.randomUUID(), "Starter"))
                .status("ACTIVE")
                .startDate(LocalDate.now().minusDays(5))
                .endDate(LocalDate.now().plusDays(25))
                .build();
    }

    @Test
    @DisplayName("isSubscriptionActive - returns true for active unexpired subscription")
    void isSubscriptionActive_trueWhenActive() {
        UUID shopId = UUID.randomUUID();
        when(subscriptionRepository.findByShopId(shopId))
                .thenReturn(Optional.of(buildActiveSubscription(shopId)));

        assertThat(subscriptionService.isSubscriptionActive(shopId)).isTrue();
    }

    @Test
    @DisplayName("isSubscriptionActive - returns false when expired")
    void isSubscriptionActive_falseWhenExpired() {
        UUID shopId = UUID.randomUUID();
        Subscription expired = buildActiveSubscription(shopId);
        expired.setEndDate(LocalDate.now().minusDays(1));
        when(subscriptionRepository.findByShopId(shopId)).thenReturn(Optional.of(expired));

        assertThat(subscriptionService.isSubscriptionActive(shopId)).isFalse();
    }

    @Test
    @DisplayName("isSubscriptionActive - returns false when no subscription")
    void isSubscriptionActive_falseWhenAbsent() {
        UUID shopId = UUID.randomUUID();
        when(subscriptionRepository.findByShopId(shopId)).thenReturn(Optional.empty());

        assertThat(subscriptionService.isSubscriptionActive(shopId)).isFalse();
    }

    @Test
    @DisplayName("activateSubscription - extends end date from current end when active")
    void activateSubscription_extendsEndDate() {
        UUID shopId = UUID.randomUUID();
        UUID planId = UUID.randomUUID();
        Subscription sub = buildActiveSubscription(shopId);
        LocalDate currentEnd = sub.getEndDate();
        SubscriptionPlan plan = buildPlan(planId, "Business");
        plan = SubscriptionPlan.builder().id(planId).name("Business")
                .price(BigDecimal.valueOf(99)).durationDays(30).active(true).build();

        when(subscriptionRepository.findByShopId(shopId)).thenReturn(Optional.of(sub));
        when(planRepository.findById(planId)).thenReturn(Optional.of(plan));
        when(subscriptionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        subscriptionService.activateSubscription(shopId, planId, "pay_123");

        assertThat(sub.getStatus()).isEqualTo("ACTIVE");
        assertThat(sub.getEndDate()).isEqualTo(currentEnd.plusDays(30));
    }

    @Test
    @DisplayName("initiateRenewal - throws when plan is inactive")
    void initiateRenewal_inactivePlan_throws() {
        UUID shopId = UUID.randomUUID();
        UUID planId = UUID.randomUUID();
        SubscriptionPlan inactivePlan = buildPlan(planId, "Starter");
        inactivePlan.setActive(false);
        Subscription sub = buildActiveSubscription(shopId);
        RenewSubscriptionRequest request = new RenewSubscriptionRequest();
        request.setPlanId(planId);

        when(subscriptionRepository.findByShopId(shopId)).thenReturn(Optional.of(sub));
        when(planRepository.findById(planId)).thenReturn(Optional.of(inactivePlan));

        assertThatThrownBy(() -> subscriptionService.initiateRenewal(shopId, request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("no longer available");
    }

    @Test
    @DisplayName("createTrialSubscription - skips if subscription already exists")
    void createTrialSubscription_skipsIfExists() {
        UUID shopId = UUID.randomUUID();
        when(subscriptionRepository.findByShopId(shopId))
                .thenReturn(Optional.of(buildActiveSubscription(shopId)));

        subscriptionService.createTrialSubscription(shopId);

        verify(subscriptionRepository, never()).save(any());
    }

    @Test
    @DisplayName("expireSubscriptions - marks expired subscriptions as EXPIRED")
    void expireSubscriptions_updatesStatus() {
        UUID shopId = UUID.randomUUID();
        Subscription sub = buildActiveSubscription(shopId);
        sub.setEndDate(LocalDate.now().minusDays(1));

        when(subscriptionRepository.findExpiredSubscriptions(LocalDate.now()))
                .thenReturn(java.util.List.of(sub));
        when(subscriptionRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

        subscriptionService.expireSubscriptions();

        assertThat(sub.getStatus()).isEqualTo("EXPIRED");
    }
}
