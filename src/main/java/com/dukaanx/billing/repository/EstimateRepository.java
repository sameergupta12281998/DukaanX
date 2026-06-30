package com.dukaanx.billing.repository;

import com.dukaanx.billing.entity.Estimate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface EstimateRepository
        extends JpaRepository<Estimate, UUID>, JpaSpecificationExecutor<Estimate> {

    @Query("SELECT e FROM Estimate e LEFT JOIN FETCH e.items WHERE e.id = :id AND e.shop.id = :shopId")
    Optional<Estimate> findByIdAndShopIdWithItems(@Param("id") UUID id,
                                                   @Param("shopId") UUID shopId);

    Optional<Estimate> findByIdAndShopIdAndDeletedFalse(UUID id, UUID shopId);
}
