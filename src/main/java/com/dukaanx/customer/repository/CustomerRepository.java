package com.dukaanx.customer.repository;

import com.dukaanx.customer.entity.Customer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

public interface CustomerRepository
        extends JpaRepository<Customer, UUID>, JpaSpecificationExecutor<Customer> {

    Optional<Customer> findByIdAndShopIdAndDeletedFalse(UUID id, UUID shopId);

    Optional<Customer> findByShopIdAndMobileAndDeletedFalse(UUID shopId, String mobile);

    boolean existsByShopIdAndMobileAndDeletedFalse(UUID shopId, String mobile);

    boolean existsByShopIdAndMobileAndIdNotAndDeletedFalse(UUID shopId, String mobile, UUID id);

    Page<Customer> findByShopIdAndOutstandingBalanceGreaterThanAndDeletedFalse(
            UUID shopId, BigDecimal balance, Pageable pageable);

    long countByShopIdAndOutstandingBalanceGreaterThanAndDeletedFalse(UUID shopId, BigDecimal balance);

    @Query("""
            SELECT COALESCE(SUM(c.outstandingBalance), 0) FROM Customer c
            WHERE c.shop.id = :shopId AND c.deleted = false
              AND c.outstandingBalance > 0
            """)
    BigDecimal sumOutstandingBalanceByShopId(@Param("shopId") UUID shopId);
}
