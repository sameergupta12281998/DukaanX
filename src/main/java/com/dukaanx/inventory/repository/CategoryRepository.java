package com.dukaanx.inventory.repository;

import com.dukaanx.inventory.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CategoryRepository extends JpaRepository<Category, UUID> {

    List<Category> findByShopIdAndDeletedFalseOrderByNameAsc(UUID shopId);

    Optional<Category> findByShopIdAndNameIgnoreCaseAndDeletedFalse(UUID shopId, String name);

    boolean existsByShopIdAndNameIgnoreCaseAndDeletedFalse(UUID shopId, String name);

    boolean existsByShopIdAndNameIgnoreCaseAndDeletedFalseAndIdNot(UUID shopId, String name, UUID id);
}
