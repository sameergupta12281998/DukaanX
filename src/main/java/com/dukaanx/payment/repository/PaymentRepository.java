package com.dukaanx.payment.repository;

import com.dukaanx.payment.entity.Payment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    Optional<Payment> findByRazorpayOrderId(String razorpayOrderId);

    Page<Payment> findByShopIdOrderByCreatedAtDesc(UUID shopId, Pageable pageable);

    @Query("SELECT p FROM Payment p JOIN FETCH p.plan WHERE p.shop.id = :shopId ORDER BY p.createdAt DESC")
    Page<Payment> findByShopIdWithPlan(@Param("shopId") UUID shopId, Pageable pageable);

    Page<Payment> findByStatus(String status, Pageable pageable);
}
