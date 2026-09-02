package com.dukaanx.inventory.repository;

import com.dukaanx.inventory.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductRepository extends JpaRepository<Product, UUID>,
        JpaSpecificationExecutor<Product> {

    Optional<Product> findByIdAndShopIdAndDeletedFalse(UUID id, UUID shopId);

    boolean existsByShopIdAndBarcodeAndDeletedFalse(UUID shopId, String barcode);

    boolean existsByShopIdAndBarcodeAndDeletedFalseAndIdNot(UUID shopId, String barcode, UUID id);

    boolean existsByShopIdAndSkuAndDeletedFalse(UUID shopId, String sku);

    boolean existsByShopIdAndSkuAndDeletedFalseAndIdNot(UUID shopId, String sku, UUID id);

    Optional<Product> findByShopIdAndBarcodeAndDeletedFalse(UUID shopId, String barcode);

    Optional<Product> findByShopIdAndNameIgnoreCaseAndDeletedFalse(UUID shopId, String name);

    @Query("""
            SELECT p FROM Product p
            WHERE p.shop.id = :shopId
              AND p.deleted = false
              AND p.active = true
              AND p.stock <= p.lowStockAlert
            ORDER BY p.stock ASC
            """)
    List<Product> findLowStockProducts(@Param("shopId") UUID shopId);

    @Query("""
            SELECT p FROM Product p
            WHERE p.shop.id = :shopId
              AND p.deleted = false
              AND p.active = true
              AND p.stock <= p.lowStockAlert
            """)
    Page<Product> findLowStockProductsPaged(@Param("shopId") UUID shopId, Pageable pageable);

    @Modifying
    @Query("UPDATE Product p SET p.stock = p.stock + :qty WHERE p.id = :id")
    int increaseStock(@Param("id") UUID id, @Param("qty") BigDecimal qty);

    @Modifying
    @Query("UPDATE Product p SET p.stock = p.stock - :qty WHERE p.id = :id AND p.stock >= :qty")
    int decreaseStock(@Param("id") UUID id, @Param("qty") BigDecimal qty);

    long countByShopIdAndDeletedFalseAndActiveTrue(UUID shopId);

    @Query("""
            SELECT COUNT(p) FROM Product p
            WHERE p.shop.id = :shopId AND p.deleted = false AND p.active = true
              AND p.stock <= 0
            """)
    long countOutOfStockByShopId(@Param("shopId") UUID shopId);

    @Query("""
            SELECT COALESCE(SUM(p.stock * p.purchasePrice), 0) FROM Product p
            WHERE p.shop.id = :shopId AND p.deleted = false AND p.active = true
            """)
    BigDecimal sumStockValueByShopId(@Param("shopId") UUID shopId);
}
