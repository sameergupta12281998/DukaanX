package com.dukaanx.reports.serviceimpl;

import com.dukaanx.billing.repository.InvoiceRepository;
import com.dukaanx.expense.repository.ExpenseRepository;
import com.dukaanx.inventory.repository.ProductRepository;
import com.dukaanx.purchase.repository.PurchaseRepository;
import com.dukaanx.reports.dto.*;
import com.dukaanx.reports.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportServiceImpl implements ReportService {

    private final InvoiceRepository invoiceRepository;
    private final PurchaseRepository purchaseRepository;
    private final ExpenseRepository expenseRepository;
    private final ProductRepository productRepository;

    @Override
    public SalesSummaryReport getSalesReport(UUID shopId, LocalDate startDate, LocalDate endDate) {
        BigDecimal total = invoiceRepository.sumGrandTotalByShopAndDateRange(shopId, startDate, endDate);
        long count = invoiceRepository.countByShopIdAndDateRange(shopId, startDate, endDate);
        BigDecimal discount = invoiceRepository.sumDiscountByShopAndDateRange(shopId, startDate, endDate);
        BigDecimal gst = invoiceRepository.sumGstByShopAndDateRange(shopId, startDate, endDate);
        BigDecimal collected = invoiceRepository.sumPaidAmountByShopAndDateRange(shopId, startDate, endDate);
        BigDecimal outstanding = invoiceRepository.sumBalanceAmountByShopAndDateRange(shopId, startDate, endDate);

        List<SalesSummaryReport.DailySalesEntry> daily = invoiceRepository
                .dailySalesByShopAndDateRange(shopId, startDate, endDate)
                .stream()
                .map(row -> SalesSummaryReport.DailySalesEntry.builder()
                        .date((LocalDate) row[0])
                        .amount((BigDecimal) row[1])
                        .count((Long) row[2])
                        .build())
                .collect(Collectors.toList());

        return SalesSummaryReport.builder()
                .startDate(startDate).endDate(endDate)
                .totalSales(total).invoiceCount(count)
                .totalDiscount(discount).totalGst(gst)
                .totalCollected(collected).totalOutstanding(outstanding)
                .dailyBreakdown(daily)
                .build();
    }

    @Override
    public PurchaseSummaryReport getPurchaseReport(UUID shopId, LocalDate startDate,
                                                    LocalDate endDate) {
        BigDecimal total = purchaseRepository.sumGrandTotalByShopAndDateRange(shopId, startDate, endDate);
        long count = purchaseRepository.countByShopIdAndDateRange(shopId, startDate, endDate);
        BigDecimal gst = purchaseRepository.sumGstByShopAndDateRange(shopId, startDate, endDate);
        BigDecimal paid = purchaseRepository.sumPaidByShopAndDateRange(shopId, startDate, endDate);
        BigDecimal outstanding = purchaseRepository.sumOutstandingByShopAndDateRange(
                shopId, startDate, endDate);

        return PurchaseSummaryReport.builder()
                .startDate(startDate).endDate(endDate)
                .totalPurchases(total).purchaseCount(count)
                .totalGst(gst).totalPaid(paid).totalOutstanding(outstanding)
                .build();
    }

    @Override
    public ExpenseSummaryReport getExpenseReport(UUID shopId, LocalDate startDate,
                                                  LocalDate endDate) {
        BigDecimal total = expenseRepository.sumByShopAndDateRange(shopId, startDate, endDate);
        long count = expenseRepository.countByShopIdAndExpenseDateBetweenAndDeletedFalse(
                shopId, startDate, endDate);

        Map<String, BigDecimal> byCategory = new LinkedHashMap<>();
        expenseRepository.sumByCategoryAndDateRange(shopId, startDate, endDate)
                .forEach(row -> byCategory.put((String) row[0], (BigDecimal) row[1]));

        List<String> top = byCategory.entrySet().stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
                .limit(5).map(Map.Entry::getKey).collect(Collectors.toList());

        return ExpenseSummaryReport.builder()
                .startDate(startDate).endDate(endDate)
                .totalExpenses(total).expenseCount(count)
                .byCategory(byCategory).topCategories(top)
                .build();
    }

    @Override
    public ProfitLossReport getProfitLossReport(UUID shopId, LocalDate startDate,
                                                 LocalDate endDate) {
        BigDecimal revenue = invoiceRepository.sumGrandTotalByShopAndDateRange(
                shopId, startDate, endDate);
        BigDecimal purchases = purchaseRepository.sumGrandTotalByShopAndDateRange(
                shopId, startDate, endDate);
        BigDecimal expenses = expenseRepository.sumByShopAndDateRange(shopId, startDate, endDate);
        BigDecimal grossProfit = revenue.subtract(purchases);
        BigDecimal netProfit = grossProfit.subtract(expenses);
        double margin = revenue.compareTo(BigDecimal.ZERO) > 0
                ? netProfit.divide(revenue, 4, RoundingMode.HALF_UP)
                        .multiply(BigDecimal.valueOf(100)).doubleValue()
                : 0.0;

        return ProfitLossReport.builder()
                .startDate(startDate).endDate(endDate)
                .totalRevenue(revenue).totalPurchases(purchases)
                .grossProfit(grossProfit).totalExpenses(expenses)
                .netProfit(netProfit).netProfitMarginPercent(margin)
                .build();
    }

    @Override
    public StockReport getStockReport(UUID shopId) {
        long total = productRepository.countByShopIdAndDeletedFalseAndActiveTrue(shopId);
        long outOfStock = productRepository.countOutOfStockByShopId(shopId);
        BigDecimal stockValue = productRepository.sumStockValueByShopId(shopId);

        List<StockReport.StockEntry> lowStockItems = productRepository
                .findLowStockProducts(shopId)
                .stream()
                .map(p -> StockReport.StockEntry.builder()
                        .productName(p.getName())
                        .sku(p.getSku())
                        .currentStock(p.getStock())
                        .lowStockAlert(p.getLowStockAlert())
                        .sellingPrice(p.getSellingPrice())
                        .build())
                .collect(Collectors.toList());

        return StockReport.builder()
                .totalProducts(total)
                .lowStockCount(lowStockItems.size())
                .outOfStockCount(outOfStock)
                .totalStockValue(stockValue)
                .lowStockItems(lowStockItems)
                .build();
    }
}
