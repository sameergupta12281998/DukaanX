package com.dukaanx.subscription.validator;

import com.dukaanx.common.exception.SubscriptionException;
import com.dukaanx.subscription.service.SubscriptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class SubscriptionGuard {

    private final SubscriptionService subscriptionService;

    /**
     * Throws SubscriptionException if the shop's subscription is expired or inactive.
     * Call this before any write operation guarded by subscription.
     */
    public void requireActive(UUID shopId) {
        if (!subscriptionService.isSubscriptionActive(shopId)) {
            throw new SubscriptionException(
                    "Your subscription has expired. Please renew to continue using this feature.",
                    "SUBSCRIPTION_EXPIRED");
        }
    }
}
