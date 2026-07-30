package com.dukaanx.purchase.repository;

import com.dukaanx.purchase.entity.PurchaseReturn;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PurchaseReturnRepository extends JpaRepository<PurchaseReturn, UUID> {

    @Query("SELECT r FROM PurchaseReturn r LEFT JOIN FETCH r.items WHERE r.id = :id AND r.shop.id = :shopId")
    Optional<PurchaseReturn> findByIdAndShopIdWithItems(@Param("id") UUID id,
                                                         @Param("shopId") UUID shopId);

    @Query("SELECT r FROM PurchaseReturn r LEFT JOIN FETCH r.items WHERE r.purchase.id = :purchaseId AND r.shop.id = :shopId")
    List<PurchaseReturn> findByPurchaseIdAndShopIdWithItems(@Param("purchaseId") UUID purchaseId,
                                                             @Param("shopId") UUID shopId);

    Page<PurchaseReturn> findByShopIdAndDeletedFalseOrderByReturnDateDesc(UUID shopId, Pageable pageable);

    long countByShopId(UUID shopId);

    @Query("""
            SELECT COALESCE(SUM(pri.quantity), 0)
            FROM PurchaseReturn r JOIN r.items pri
            WHERE r.shop.id = :shopId AND pri.purchaseItem.id = :purchaseItemId
            """)
    BigDecimal sumReturnedQuantityByPurchaseItem(@Param("shopId") UUID shopId,
                                                  @Param("purchaseItemId") UUID purchaseItemId);
}
