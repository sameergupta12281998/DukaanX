package com.dukaanx.inventory.repository;

import com.dukaanx.inventory.entity.ProductBatch;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface ProductBatchRepository extends JpaRepository<ProductBatch, UUID> {

    @Query("""
            SELECT b FROM ProductBatch b
            WHERE b.shopId = :shopId AND b.expiryDate <= :cutoff
            ORDER BY b.expiryDate ASC
            """)
    List<ProductBatch> findExpiringByShopId(@Param("shopId") UUID shopId, @Param("cutoff") LocalDate cutoff);

    List<ProductBatch> findByShopIdAndProductIdOrderByExpiryDateAsc(UUID shopId, UUID productId);
}
