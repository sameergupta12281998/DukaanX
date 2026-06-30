package com.dukaanx.expense.service;

import com.dukaanx.audit.service.AuditService;
import com.dukaanx.common.exception.BusinessException;
import com.dukaanx.common.exception.DuplicateResourceException;
import com.dukaanx.common.exception.ResourceNotFoundException;
import com.dukaanx.expense.dto.ExpenseCategoryRequest;
import com.dukaanx.expense.dto.ExpenseRequest;
import com.dukaanx.expense.entity.Expense;
import com.dukaanx.expense.entity.ExpenseCategory;
import com.dukaanx.expense.mapper.ExpenseMapper;
import com.dukaanx.expense.repository.ExpenseCategoryRepository;
import com.dukaanx.expense.repository.ExpenseRepository;
import com.dukaanx.expense.serviceimpl.ExpenseServiceImpl;
import com.dukaanx.shop.entity.Shop;
import com.dukaanx.shop.repository.ShopRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ExpenseService Unit Tests")
class ExpenseServiceTest {

    @Mock private ExpenseRepository expenseRepository;
    @Mock private ExpenseCategoryRepository categoryRepository;
    @Mock private ShopRepository shopRepository;
    @Mock private ExpenseMapper expenseMapper;
    @Mock private AuditService auditService;

    @InjectMocks private ExpenseServiceImpl expenseService;

    @Test
    @DisplayName("createCategory - throws on duplicate name")
    void createCategory_duplicate_throws() {
        UUID shopId = UUID.randomUUID();
        ExpenseCategoryRequest req = new ExpenseCategoryRequest();
        req.setName("Rent");
        when(categoryRepository.existsByShopIdAndNameIgnoreCaseAndDeletedFalse(shopId, "Rent"))
                .thenReturn(true);

        assertThatThrownBy(() -> expenseService.createCategory(shopId, req))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("Rent");
    }

    @Test
    @DisplayName("createCategory - saves with trimmed name")
    void createCategory_trimsName() {
        UUID shopId = UUID.randomUUID();
        ExpenseCategoryRequest req = new ExpenseCategoryRequest();
        req.setName("  Utilities  ");
        when(categoryRepository.existsByShopIdAndNameIgnoreCaseAndDeletedFalse(shopId, "  Utilities  "))
                .thenReturn(false);
        when(shopRepository.findById(shopId))
                .thenReturn(Optional.of(Shop.builder().id(shopId).build()));
        ExpenseCategory saved = ExpenseCategory.builder()
                .id(UUID.randomUUID()).name("Utilities").build();
        when(categoryRepository.save(any())).thenReturn(saved);
        when(expenseMapper.toCategoryResponse(saved)).thenReturn(null);

        expenseService.createCategory(shopId, req);

        verify(categoryRepository).save(argThat(c -> "Utilities".equals(c.getName())));
    }

    @Test
    @DisplayName("createExpense - throws on invalid payment mode")
    void createExpense_invalidPaymentMode_throws() {
        UUID shopId = UUID.randomUUID();
        ExpenseRequest req = new ExpenseRequest();
        req.setCategoryId(UUID.randomUUID());
        req.setDescription("Staff lunch"); req.setAmount(BigDecimal.valueOf(500));
        req.setPaymentMode("BITCOIN"); req.setExpenseDate(LocalDate.now());

        assertThatThrownBy(() -> expenseService.createExpense(shopId, req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Invalid payment mode");
    }

    @Test
    @DisplayName("createExpense - category not found throws")
    void createExpense_categoryNotFound_throws() {
        UUID shopId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        ExpenseRequest req = new ExpenseRequest();
        req.setCategoryId(catId); req.setDescription("Rent"); req.setAmount(BigDecimal.valueOf(10000));
        req.setPaymentMode("CASH"); req.setExpenseDate(LocalDate.now());

        when(categoryRepository.findByIdAndShopIdAndDeletedFalse(catId, shopId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> expenseService.createExpense(shopId, req))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("category not found");
    }

    @Test
    @DisplayName("getExpense - throws when not found")
    void getExpense_notFound_throws() {
        UUID shopId = UUID.randomUUID();
        UUID expenseId = UUID.randomUUID();
        when(expenseRepository.findByIdAndShopIdAndDeletedFalse(expenseId, shopId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> expenseService.getExpense(shopId, expenseId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("deleteExpense - soft deletes expense")
    void deleteExpense_softDeletes() {
        UUID shopId = UUID.randomUUID();
        Expense expense = Expense.builder()
                .id(UUID.randomUUID()).amount(BigDecimal.valueOf(1000)).build();
        when(expenseRepository.findByIdAndShopIdAndDeletedFalse(expense.getId(), shopId))
                .thenReturn(Optional.of(expense));

        expenseService.deleteExpense(shopId, expense.getId());

        assertThat(expense.isDeleted()).isTrue();
        verify(expenseRepository).save(expense);
    }
}
