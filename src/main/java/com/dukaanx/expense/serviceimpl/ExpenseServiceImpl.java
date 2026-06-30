package com.dukaanx.expense.serviceimpl;

import com.dukaanx.audit.service.AuditService;
import com.dukaanx.common.exception.BusinessException;
import com.dukaanx.common.exception.DuplicateResourceException;
import com.dukaanx.common.exception.ResourceNotFoundException;
import com.dukaanx.common.response.PagedResponse;
import com.dukaanx.expense.dto.*;
import com.dukaanx.expense.entity.Expense;
import com.dukaanx.expense.entity.ExpenseCategory;
import com.dukaanx.expense.mapper.ExpenseMapper;
import com.dukaanx.expense.repository.ExpenseCategoryRepository;
import com.dukaanx.expense.repository.ExpenseRepository;
import com.dukaanx.expense.service.ExpenseService;
import com.dukaanx.shop.repository.ShopRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ExpenseServiceImpl implements ExpenseService {

    private static final Set<String> PAYMENT_MODES =
            Set.of("CASH", "UPI", "CARD", "BANK_TRANSFER", "CHEQUE");
    private static final Set<String> ALLOWED_TYPES =
            Set.of("image/jpeg", "image/png", "image/webp");
    private static final long MAX_SIZE = 2 * 1024 * 1024L;
    private static final String UPLOAD_DIR = "uploads/receipts/";

    private final ExpenseRepository expenseRepository;
    private final ExpenseCategoryRepository categoryRepository;
    private final ShopRepository shopRepository;
    private final ExpenseMapper expenseMapper;
    private final AuditService auditService;

    @Override
    public List<ExpenseCategoryResponse> getCategories(UUID shopId) {
        return categoryRepository.findByShopIdAndDeletedFalseOrderByNameAsc(shopId)
                .stream().map(expenseMapper::toCategoryResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public ExpenseCategoryResponse createCategory(UUID shopId, ExpenseCategoryRequest request) {
        if (categoryRepository.existsByShopIdAndNameIgnoreCaseAndDeletedFalse(
                shopId, request.getName())) {
            throw new DuplicateResourceException(
                    "Category '" + request.getName() + "' already exists");
        }
        var shop = shopRepository.findById(shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Shop not found"));
        ExpenseCategory category = ExpenseCategory.builder()
                .shop(shop).name(request.getName().trim()).icon(request.getIcon()).build();
        category = categoryRepository.save(category);
        return expenseMapper.toCategoryResponse(category);
    }

    @Override
    @Transactional
    public ExpenseCategoryResponse updateCategory(UUID shopId, UUID categoryId,
                                                   ExpenseCategoryRequest request) {
        ExpenseCategory category = findCategory(shopId, categoryId);
        if (categoryRepository.existsByShopIdAndNameIgnoreCaseAndIdNotAndDeletedFalse(
                shopId, request.getName(), categoryId)) {
            throw new DuplicateResourceException("Category name already exists");
        }
        expenseMapper.updateCategoryFromRequest(request, category);
        category.setName(request.getName().trim());
        category = categoryRepository.save(category);
        return expenseMapper.toCategoryResponse(category);
    }

    @Override
    @Transactional
    public void deleteCategory(UUID shopId, UUID categoryId) {
        ExpenseCategory category = findCategory(shopId, categoryId);
        category.setDeleted(true);
        categoryRepository.save(category);
    }

    @Override
    public PagedResponse<ExpenseResponse> getExpenses(UUID shopId, UUID categoryId,
            LocalDate startDate, LocalDate endDate, String paymentMode, Pageable pageable) {
        Specification<Expense> spec = (root, query, cb) -> cb.and(
                cb.equal(root.get("shop").get("id"), shopId),
                cb.isFalse(root.get("deleted")));
        if (categoryId != null) {
            final UUID cid = categoryId;
            spec = spec.and((root, query, cb) ->
                    cb.equal(root.get("category").get("id"), cid));
        }
        if (startDate != null && endDate != null) {
            final LocalDate sd = startDate, ed = endDate;
            spec = spec.and((root, query, cb) ->
                    cb.between(root.get("expenseDate"), sd, ed));
        }
        if (paymentMode != null && !paymentMode.isBlank()) {
            final String pm = paymentMode;
            spec = spec.and((root, query, cb) -> cb.equal(root.get("paymentMode"), pm));
        }
        Page<Expense> page = expenseRepository.findAll(spec, pageable);
        return PagedResponse.of(page, page.map(expenseMapper::toExpenseResponse).getContent());
    }

    @Override
    public ExpenseResponse getExpense(UUID shopId, UUID expenseId) {
        return expenseMapper.toExpenseResponse(findExpense(shopId, expenseId));
    }

    @Override
    @Transactional
    public ExpenseResponse createExpense(UUID shopId, ExpenseRequest request) {
        validatePaymentMode(request.getPaymentMode());
        ExpenseCategory category = findCategory(shopId, request.getCategoryId());
        var shop = shopRepository.findById(shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Shop not found"));
        Expense expense = Expense.builder()
                .shop(shop).category(category)
                .description(request.getDescription())
                .amount(request.getAmount())
                .paymentMode(request.getPaymentMode())
                .expenseDate(request.getExpenseDate())
                .notes(request.getNotes())
                .build();
        expense = expenseRepository.save(expense);
        auditService.log("EXPENSE_CREATED", "Expense", expense.getId().toString(),
                "Created expense ₹" + request.getAmount() + " for " + category.getName());
        return expenseMapper.toExpenseResponse(expense);
    }

    @Override
    @Transactional
    public ExpenseResponse updateExpense(UUID shopId, UUID expenseId, ExpenseRequest request) {
        validatePaymentMode(request.getPaymentMode());
        Expense expense = findExpense(shopId, expenseId);
        ExpenseCategory category = findCategory(shopId, request.getCategoryId());
        expense.setCategory(category);
        expense.setDescription(request.getDescription());
        expense.setAmount(request.getAmount());
        expense.setPaymentMode(request.getPaymentMode());
        expense.setExpenseDate(request.getExpenseDate());
        expense.setNotes(request.getNotes());
        expense = expenseRepository.save(expense);
        auditService.log("EXPENSE_UPDATED", "Expense", expenseId.toString(),
                "Updated expense ₹" + request.getAmount());
        return expenseMapper.toExpenseResponse(expense);
    }

    @Override
    @Transactional
    public void deleteExpense(UUID shopId, UUID expenseId) {
        Expense expense = findExpense(shopId, expenseId);
        expense.setDeleted(true);
        expenseRepository.save(expense);
        auditService.log("EXPENSE_DELETED", "Expense", expenseId.toString(),
                "Deleted expense of ₹" + expense.getAmount());
    }

    @Override
    @Transactional
    public String uploadReceipt(UUID shopId, UUID expenseId, MultipartFile file) {
        if (file == null || file.isEmpty())
            throw new BusinessException("Receipt file is required", "EMPTY_FILE");
        if (!ALLOWED_TYPES.contains(file.getContentType()))
            throw new BusinessException("Only JPEG, PNG, WebP allowed", "INVALID_FILE_TYPE");
        if (file.getSize() > MAX_SIZE)
            throw new BusinessException("File exceeds 2MB limit", "FILE_TOO_LARGE");

        Expense expense = findExpense(shopId, expenseId);
        try {
            Path uploadPath = Paths.get(UPLOAD_DIR);
            if (!Files.exists(uploadPath)) Files.createDirectories(uploadPath);
            String ext = file.getOriginalFilename() != null
                    ? file.getOriginalFilename().substring(
                            file.getOriginalFilename().lastIndexOf('.')) : ".jpg";
            String filename = expenseId + "_" + System.currentTimeMillis() + ext;
            Path filePath = uploadPath.resolve(filename);
            Files.copy(file.getInputStream(), filePath);
            String url = "/" + UPLOAD_DIR + filename;
            expense.setReceiptUrl(url);
            expenseRepository.save(expense);
            return url;
        } catch (IOException e) {
            throw new BusinessException("Failed to upload receipt", "UPLOAD_FAILED");
        }
    }

    private void validatePaymentMode(String mode) {
        if (!PAYMENT_MODES.contains(mode))
            throw new BusinessException("Invalid payment mode: " + mode, "INVALID_PAYMENT_MODE");
    }

    private ExpenseCategory findCategory(UUID shopId, UUID categoryId) {
        return categoryRepository.findByIdAndShopIdAndDeletedFalse(categoryId, shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Expense category not found"));
    }

    private Expense findExpense(UUID shopId, UUID expenseId) {
        return expenseRepository.findByIdAndShopIdAndDeletedFalse(expenseId, shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Expense not found"));
    }
}
