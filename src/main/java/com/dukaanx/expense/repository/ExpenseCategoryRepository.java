package com.dukaanx.expense.repository;

import com.dukaanx.expense.entity.ExpenseCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExpenseCategoryRepository extends JpaRepository<ExpenseCategory, UUID> {

    List<ExpenseCategory> findByShopIdAndDeletedFalseOrderByNameAsc(UUID shopId);

    Optional<ExpenseCategory> findByIdAndShopIdAndDeletedFalse(UUID id, UUID shopId);

    boolean existsByShopIdAndNameIgnoreCaseAndDeletedFalse(UUID shopId, String name);

    boolean existsByShopIdAndNameIgnoreCaseAndIdNotAndDeletedFalse(UUID shopId, String name, UUID id);
}
