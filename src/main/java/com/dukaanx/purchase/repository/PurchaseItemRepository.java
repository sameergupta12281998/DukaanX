package com.dukaanx.purchase.repository;

import com.dukaanx.purchase.entity.PurchaseItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface PurchaseItemRepository extends JpaRepository<PurchaseItem, UUID> {

    @Query("""
            SELECT pi FROM PurchaseItem pi
            WHERE pi.id = :id AND pi.purchase.id = :purchaseId AND pi.purchase.shop.id = :shopId
            """)
    Optional<PurchaseItem> findByIdAndPurchaseIdAndShopId(@Param("id") UUID id,
                                                            @Param("purchaseId") UUID purchaseId,
                                                            @Param("shopId") UUID shopId);
}
