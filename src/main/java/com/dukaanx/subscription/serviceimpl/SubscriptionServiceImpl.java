package com.dukaanx.subscription.serviceimpl;

import com.dukaanx.audit.service.AuditService;
import com.dukaanx.common.exception.BusinessException;
import com.dukaanx.common.exception.ResourceNotFoundException;
import com.dukaanx.shop.entity.Shop;
import com.dukaanx.shop.repository.ShopRepository;
import com.dukaanx.subscription.dto.RenewSubscriptionRequest;
import com.dukaanx.subscription.dto.SubscriptionPlanResponse;
import com.dukaanx.subscription.dto.SubscriptionResponse;
import com.dukaanx.subscription.entity.Subscription;
import com.dukaanx.subscription.entity.SubscriptionPlan;
import com.dukaanx.subscription.mapper.SubscriptionMapper;
import com.dukaanx.subscription.repository.SubscriptionPlanRepository;
import com.dukaanx.subscription.repository.SubscriptionRepository;
import com.dukaanx.subscription.service.SubscriptionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SubscriptionServiceImpl implements SubscriptionService {

    private final SubscriptionRepository subscriptionRepository;
    private final SubscriptionPlanRepository planRepository;
    private final ShopRepository shopRepository;
    private final SubscriptionMapper subscriptionMapper;
    private final AuditService auditService;

    private static final int TRIAL_DAYS = 14;

    @Override
    @Cacheable(value = "subscription", key = "'plans'")
    @Transactional(readOnly = true)
    public List<SubscriptionPlanResponse> getAllPlans() {
        // Collectors.toList() (a real ArrayList) rather than Stream.toList() (an
        // internal immutable JDK type) — the Redis cache serializer's default
        // typing cannot round-trip the immutable list's runtime class.
        return planRepository.findByActiveTrue().stream()
                .map(subscriptionMapper::toPlanResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Cacheable(value = "subscription", key = "#shopId")
    @Transactional(readOnly = true)
    public SubscriptionResponse getMySubscription(UUID shopId) {
        Subscription subscription = subscriptionRepository.findByShopIdWithDetails(shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Subscription", "shopId", shopId));
        return subscriptionMapper.toResponse(subscription);
    }

    @Override
    @Transactional(readOnly = true)
    public SubscriptionResponse getSubscriptionByShopId(UUID shopId) {
        Subscription subscription = subscriptionRepository.findByShopIdWithDetails(shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Subscription", "shopId", shopId));
        return subscriptionMapper.toResponse(subscription);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isSubscriptionActive(UUID shopId) {
        return subscriptionRepository.findByShopId(shopId)
                .map(sub -> {
                    boolean notExpired = !LocalDate.now().isAfter(sub.getEndDate());
                    boolean activeStatus = "ACTIVE".equals(sub.getStatus())
                            || "TRIAL".equals(sub.getStatus());
                    return notExpired && activeStatus;
                })
                .orElse(false);
    }

    @Override
    @CacheEvict(value = "subscription", key = "#shopId")
    @Transactional
    public SubscriptionResponse initiateRenewal(UUID shopId, RenewSubscriptionRequest request) {
        Subscription subscription = subscriptionRepository.findByShopId(shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Subscription", "shopId", shopId));

        SubscriptionPlan plan = planRepository.findById(request.getPlanId())
                .orElseThrow(() -> new ResourceNotFoundException("Plan", "id", request.getPlanId()));

        if (!plan.isActive()) {
            throw new BusinessException("Selected plan is no longer available", "PLAN_INACTIVE");
        }

        subscription.setPlan(plan);
        subscription.setStatus("PENDING_PAYMENT");
        subscription = subscriptionRepository.save(subscription);

        auditService.log("SUBSCRIPTION_RENEWAL_INITIATED", "Subscription",
                subscription.getId().toString(),
                "Renewal initiated for plan: " + plan.getName());

        return subscriptionMapper.toResponse(subscription);
    }

    @Override
    @CacheEvict(value = "subscription", key = "#shopId")
    @Transactional
    public void activateSubscription(UUID shopId, UUID planId, String razorpayPaymentId) {
        Subscription subscription = subscriptionRepository.findByShopId(shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Subscription", "shopId", shopId));

        SubscriptionPlan plan = planRepository.findById(planId)
                .orElseThrow(() -> new ResourceNotFoundException("Plan", "id", planId));

        LocalDate startDate = LocalDate.now();
        LocalDate endDate;

        if ("ACTIVE".equals(subscription.getStatus()) || "TRIAL".equals(subscription.getStatus())) {
            LocalDate baseDate = subscription.getEndDate().isAfter(startDate)
                    ? subscription.getEndDate()
                    : startDate;
            endDate = baseDate.plusDays(plan.getDurationDays());
        } else {
            endDate = startDate.plusDays(plan.getDurationDays());
        }

        subscription.setPlan(plan);
        subscription.setStatus("ACTIVE");
        subscription.setStartDate(startDate);
        subscription.setEndDate(endDate);
        subscriptionRepository.save(subscription);

        auditService.log("SUBSCRIPTION_ACTIVATED", "Subscription",
                subscription.getId().toString(),
                String.format("Plan: %s, valid until: %s, payment: %s",
                        plan.getName(), endDate, razorpayPaymentId));

        log.info("Subscription activated for shop: {}, plan: {}, until: {}",
                shopId, plan.getName(), endDate);
    }

    @Override
    @Transactional
    @Scheduled(cron = "0 0 1 * * *")
    public void expireSubscriptions() {
        List<Subscription> expired = subscriptionRepository
                .findExpiredSubscriptions(LocalDate.now());
        if (expired.isEmpty()) return;

        expired.forEach(sub -> {
            sub.setStatus("EXPIRED");
            auditService.log("SUBSCRIPTION_EXPIRED", "Subscription",
                    sub.getId().toString(),
                    "Subscription expired for shop: " + sub.getShop().getId());
        });

        subscriptionRepository.saveAll(expired);
        log.info("Expired {} subscriptions", expired.size());
    }

    @Override
    @Transactional
    public void createTrialSubscription(UUID shopId) {
        if (subscriptionRepository.findByShopId(shopId).isPresent()) {
            return;
        }

        Shop shop = shopRepository.findById(shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Shop", "id", shopId));

        SubscriptionPlan starterPlan = planRepository
                .findByNameIgnoreCase("Starter")
                .orElseThrow(() -> new ResourceNotFoundException("Starter plan not found"));

        LocalDate today = LocalDate.now();
        LocalDate trialEnd = today.plusDays(TRIAL_DAYS);

        Subscription subscription = Subscription.builder()
                .shop(shop)
                .plan(starterPlan)
                .status("TRIAL")
                .startDate(today)
                .endDate(trialEnd)
                .trialEndDate(trialEnd)
                .autoRenew(false)
                .build();

        subscriptionRepository.save(subscription);
        log.info("Trial subscription created for shop: {}, expires: {}", shopId, trialEnd);
    }
}
