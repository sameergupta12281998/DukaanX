package com.dukaanx.subscription.service;

import com.dukaanx.subscription.dto.RenewSubscriptionRequest;
import com.dukaanx.subscription.dto.SubscriptionPlanResponse;
import com.dukaanx.subscription.dto.SubscriptionResponse;

import java.util.List;
import java.util.UUID;

public interface SubscriptionService {

    List<SubscriptionPlanResponse> getAllPlans();

    SubscriptionResponse getMySubscription(UUID shopId);

    SubscriptionResponse getSubscriptionByShopId(UUID shopId);

    boolean isSubscriptionActive(UUID shopId);

    SubscriptionResponse initiateRenewal(UUID shopId, RenewSubscriptionRequest request);

    void activateSubscription(UUID shopId, UUID planId, String razorpayPaymentId);

    void expireSubscriptions();

    void createTrialSubscription(UUID shopId);
}
