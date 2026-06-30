package com.dukaanx.customer.repository;

import com.dukaanx.customer.entity.CustomerLedger;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public interface CustomerLedgerRepository extends JpaRepository<CustomerLedger, UUID> {

    Page<CustomerLedger> findByCustomerIdOrderByTransactionDateDescCreatedAtDesc(
            UUID customerId, Pageable pageable);

    @Query("""
            SELECT COALESCE(SUM(CASE WHEN l.transactionType = 'SALE' THEN l.amount
                                     WHEN l.transactionType = 'RETURN' THEN -l.amount ELSE 0 END), 0)
            FROM CustomerLedger l
            WHERE l.shopId = :shopId
              AND l.transactionDate BETWEEN :startDate AND :endDate
            """)
    BigDecimal sumSalesByShopAndDateRange(
            @Param("shopId") UUID shopId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);

    @Query("""
            SELECT COALESCE(SUM(l.amount), 0)
            FROM CustomerLedger l
            WHERE l.shopId = :shopId
              AND l.transactionType = 'PAYMENT'
              AND l.transactionDate BETWEEN :startDate AND :endDate
            """)
    BigDecimal sumPaymentsByShopAndDateRange(
            @Param("shopId") UUID shopId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);
}
