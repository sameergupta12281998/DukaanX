package com.dukaanx.purchase.repository;

import com.dukaanx.purchase.entity.Purchase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public interface PurchaseRepository extends JpaRepository<Purchase, UUID> {

    @Query("SELECT p FROM Purchase p LEFT JOIN FETCH p.items WHERE p.id = :id AND p.shop.id = :shopId")
    Optional<Purchase> findByIdAndShopIdWithItems(@Param("id") UUID id,
                                                   @Param("shopId") UUID shopId);

    Page<Purchase> findByShopIdAndDeletedFalseOrderByPurchaseDateDesc(UUID shopId, Pageable pageable);

    Page<Purchase> findByShopIdAndSupplierIdAndDeletedFalseOrderByPurchaseDateDesc(
            UUID shopId, UUID supplierId, Pageable pageable);

    @Query("""
            SELECT p FROM Purchase p WHERE p.shop.id = :shopId AND p.deleted = false
              AND p.purchaseDate BETWEEN :start AND :end
            ORDER BY p.purchaseDate DESC
            """)
    Page<Purchase> findByShopIdAndDateRange(@Param("shopId") UUID shopId,
                                             @Param("start") LocalDate start,
                                             @Param("end") LocalDate end,
                                             Pageable pageable);

    @Query("""
            SELECT COALESCE(SUM(p.grandTotal), 0) FROM Purchase p
            WHERE p.shop.id = :shopId AND p.deleted = false
              AND p.purchaseDate BETWEEN :start AND :end
            """)
    BigDecimal sumGrandTotalByShopAndDateRange(@Param("shopId") UUID shopId,
                                               @Param("start") LocalDate start,
                                               @Param("end") LocalDate end);

    @Query("""
            SELECT COUNT(p) FROM Purchase p
            WHERE p.shop.id = :shopId AND p.deleted = false
              AND p.purchaseDate BETWEEN :start AND :end
            """)
    long countByShopIdAndDateRange(@Param("shopId") UUID shopId,
                                   @Param("start") LocalDate start,
                                   @Param("end") LocalDate end);

    @Query("""
            SELECT COALESCE(SUM(p.totalGst), 0) FROM Purchase p
            WHERE p.shop.id = :shopId AND p.deleted = false
              AND p.purchaseDate BETWEEN :start AND :end
            """)
    BigDecimal sumGstByShopAndDateRange(@Param("shopId") UUID shopId,
                                        @Param("start") LocalDate start,
                                        @Param("end") LocalDate end);

    @Query("""
            SELECT COALESCE(SUM(p.paidAmount), 0) FROM Purchase p
            WHERE p.shop.id = :shopId AND p.deleted = false
              AND p.purchaseDate BETWEEN :start AND :end
            """)
    BigDecimal sumPaidByShopAndDateRange(@Param("shopId") UUID shopId,
                                         @Param("start") LocalDate start,
                                         @Param("end") LocalDate end);

    @Query("""
            SELECT COALESCE(SUM(p.balanceAmount), 0) FROM Purchase p
            WHERE p.shop.id = :shopId AND p.deleted = false
              AND p.purchaseDate BETWEEN :start AND :end
            """)
    BigDecimal sumOutstandingByShopAndDateRange(@Param("shopId") UUID shopId,
                                                @Param("start") LocalDate start,
                                                @Param("end") LocalDate end);
}
