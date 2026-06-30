package com.dukaanx.subscription.repository;

import com.dukaanx.subscription.entity.Subscription;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SubscriptionRepository extends JpaRepository<Subscription, UUID> {

    Optional<Subscription> findByShopId(UUID shopId);

    @Query("SELECT s FROM Subscription s WHERE s.status IN ('ACTIVE','TRIAL') AND s.endDate < :today")
    List<Subscription> findExpiredSubscriptions(@Param("today") LocalDate today);

    @Query("SELECT s FROM Subscription s WHERE s.status IN ('ACTIVE','TRIAL') AND s.endDate = :date")
    List<Subscription> findSubscriptionsExpiringOn(@Param("date") LocalDate date);

    @Query("SELECT s FROM Subscription s JOIN FETCH s.plan JOIN FETCH s.shop WHERE s.shop.id = :shopId")
    Optional<Subscription> findByShopIdWithDetails(@Param("shopId") UUID shopId);

    Page<Subscription> findByStatus(String status, Pageable pageable);

    long countByStatus(String status);

    @Query("SELECT COALESCE(SUM(s.plan.price), 0) FROM Subscription s WHERE s.status = 'ACTIVE'")
    java.math.BigDecimal sumRevenueFromActiveSubscriptions();
}
