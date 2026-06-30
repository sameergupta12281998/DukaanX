package com.dukaanx.inventory.repository;

import com.dukaanx.inventory.entity.Brand;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface BrandRepository extends JpaRepository<Brand, UUID> {

    List<Brand> findByShopIdAndDeletedFalseOrderByNameAsc(UUID shopId);

    boolean existsByShopIdAndNameIgnoreCaseAndDeletedFalse(UUID shopId, String name);

    boolean existsByShopIdAndNameIgnoreCaseAndDeletedFalseAndIdNot(UUID shopId, String name, UUID id);
}
