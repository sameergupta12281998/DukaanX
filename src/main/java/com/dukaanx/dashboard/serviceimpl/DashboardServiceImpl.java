package com.dukaanx.dashboard.serviceimpl;

import com.dukaanx.billing.mapper.BillingMapper;
import com.dukaanx.billing.repository.InvoiceRepository;
import com.dukaanx.customer.repository.CustomerRepository;
import com.dukaanx.dashboard.dto.*;
import com.dukaanx.dashboard.service.DashboardService;
import com.dukaanx.expense.repository.ExpenseRepository;
import com.dukaanx.inventory.mapper.InventoryMapper;
import com.dukaanx.inventory.repository.ProductRepository;
import com.dukaanx.inventory.service.InventoryService;
import com.dukaanx.purchase.repository.PurchaseRepository;
import com.dukaanx.purchase.repository.SupplierRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardServiceImpl implements DashboardService {

    private final InvoiceRepository invoiceRepository;
    private final PurchaseRepository purchaseRepository;
    private final ExpenseRepository expenseRepository;
    private final CustomerRepository customerRepository;
    private final SupplierRepository supplierRepository;
    private final ProductRepository productRepository;
    private final InventoryService inventoryService;
    private final BillingMapper billingMapper;
    private final InventoryMapper inventoryMapper;

    @Override
    public DashboardResponse getDashboard(UUID shopId) {
        LocalDate today = LocalDate.now();
        LocalDate monthStart = today.withDayOfMonth(1);

        return DashboardResponse.builder()
                .today(buildSummary(shopId, today, today))
                .currentMonth(buildSummary(shopId, monthStart, today))
                .outstandings(buildOutstandings(shopId))
                .recentActivity(buildRecentActivity(shopId))
                .build();
    }

    private TodaySummary buildSummary(UUID shopId, LocalDate start, LocalDate end) {
        BigDecimal sales = invoiceRepository.sumGrandTotalByShopAndDateRange(shopId, start, end);
        long invoiceCount = invoiceRepository.countByShopIdAndDateRange(shopId, start, end);
        BigDecimal purchases = purchaseRepository.sumGrandTotalByShopAndDateRange(shopId, start, end);
        long purchaseCount = purchaseRepository.countByShopIdAndDateRange(shopId, start, end);
        BigDecimal expenses = expenseRepository.sumByShopAndDateRange(shopId, start, end);
        long expenseCount = expenseRepository.countByShopIdAndExpenseDateBetweenAndDeletedFalse(
                shopId, start, end);
        BigDecimal net = sales.subtract(purchases).subtract(expenses);
        return TodaySummary.builder()
                .totalSales(sales).invoiceCount(invoiceCount)
                .totalPurchases(purchases).purchaseCount(purchaseCount)
                .totalExpenses(expenses).expenseCount(expenseCount)
                .netRevenue(net)
                .build();
    }

    private OutstandingsSummary buildOutstandings(UUID shopId) {
        BigDecimal custOutstanding = customerRepository.sumOutstandingBalanceByShopId(shopId);
        long custCount = customerRepository
                .countByShopIdAndOutstandingBalanceGreaterThanAndDeletedFalse(
                        shopId, BigDecimal.ZERO);
        BigDecimal suppOutstanding = supplierRepository.sumOutstandingPayableByShopId(shopId);
        long suppCount = supplierRepository
                .countByShopIdAndDeletedFalseAndOutstandingPayableGreaterThan(
                        shopId, BigDecimal.ZERO);
        return OutstandingsSummary.builder()
                .totalCustomerOutstanding(custOutstanding).customersWithOutstanding(custCount)
                .totalSupplierOutstanding(suppOutstanding).suppliersWithOutstanding(suppCount)
                .build();
    }

    private RecentActivity buildRecentActivity(UUID shopId) {
        var recentInvoices = invoiceRepository
                .findTop5ByShopIdAndDeletedFalseOrderByCreatedAtDesc(shopId)
                .stream().map(billingMapper::toInvoiceSummaryResponse).collect(Collectors.toList());
        var lowStock = productRepository.findLowStockProducts(shopId)
                .stream().limit(10).map(inventoryMapper::toProductResponse)
                .collect(Collectors.toList());
        var expiringBatches = inventoryService.getExpiringBatches(shopId, 30)
                .stream().limit(10).collect(Collectors.toList());
        return RecentActivity.builder()
                .recentInvoices(recentInvoices).lowStockProducts(lowStock)
                .expiringBatches(expiringBatches).build();
    }
}
