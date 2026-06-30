package com.dukaanx.expense.repository;

import com.dukaanx.expense.entity.Expense;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExpenseRepository
        extends JpaRepository<Expense, UUID>, JpaSpecificationExecutor<Expense> {

    Optional<Expense> findByIdAndShopIdAndDeletedFalse(UUID id, UUID shopId);

    long countByShopIdAndExpenseDateBetweenAndDeletedFalse(UUID shopId,
                                                            LocalDate start, LocalDate end);

    @Query("""
            SELECT COALESCE(SUM(e.amount), 0) FROM Expense e
            WHERE e.shop.id = :shopId AND e.deleted = false
              AND e.expenseDate BETWEEN :start AND :end
            """)
    BigDecimal sumByShopAndDateRange(@Param("shopId") UUID shopId,
                                     @Param("start") LocalDate start,
                                     @Param("end") LocalDate end);

    @Query("""
            SELECT e.category.name, COALESCE(SUM(e.amount), 0)
            FROM Expense e
            WHERE e.shop.id = :shopId AND e.deleted = false
              AND e.expenseDate BETWEEN :start AND :end
            GROUP BY e.category.name
            ORDER BY SUM(e.amount) DESC
            """)
    List<Object[]> sumByCategoryAndDateRange(@Param("shopId") UUID shopId,
                                              @Param("start") LocalDate start,
                                              @Param("end") LocalDate end);
}
