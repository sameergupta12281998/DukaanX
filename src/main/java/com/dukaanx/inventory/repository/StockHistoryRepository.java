package com.dukaanx.inventory.repository;

import com.dukaanx.inventory.entity.StockHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface StockHistoryRepository extends JpaRepository<StockHistory, UUID> {

    Page<StockHistory> findByProductIdOrderByCreatedAtDesc(UUID productId, Pageable pageable);

    Page<StockHistory> findByShopIdOrderByCreatedAtDesc(UUID shopId, Pageable pageable);
}
