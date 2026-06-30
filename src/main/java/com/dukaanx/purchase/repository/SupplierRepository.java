package com.dukaanx.purchase.repository;

import com.dukaanx.purchase.entity.Supplier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

public interface SupplierRepository extends JpaRepository<Supplier, UUID> {

    Optional<Supplier> findByIdAndShopIdAndDeletedFalse(UUID id, UUID shopId);

    Page<Supplier> findByShopIdAndDeletedFalse(UUID shopId, Pageable pageable);

    Page<Supplier> findByShopIdAndDeletedFalseAndNameContainingIgnoreCase(
            UUID shopId, String keyword, Pageable pageable);

    boolean existsByShopIdAndMobileAndDeletedFalse(UUID shopId, String mobile);

    boolean existsByShopIdAndMobileAndIdNotAndDeletedFalse(UUID shopId, String mobile, UUID id);

    long countByShopIdAndDeletedFalseAndOutstandingPayableGreaterThan(UUID shopId,
                                                                       BigDecimal amount);

    @Query("""
            SELECT COALESCE(SUM(s.outstandingPayable), 0) FROM Supplier s
            WHERE s.shop.id = :shopId AND s.deleted = false AND s.outstandingPayable > 0
            """)
    BigDecimal sumOutstandingPayableByShopId(@Param("shopId") UUID shopId);
}
