package com.dukaanx.subscription.repository;

import com.dukaanx.subscription.entity.SubscriptionPlan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SubscriptionPlanRepository extends JpaRepository<SubscriptionPlan, UUID> {

    List<SubscriptionPlan> findByActiveTrue();

    Optional<SubscriptionPlan> findByNameIgnoreCase(String name);
}
