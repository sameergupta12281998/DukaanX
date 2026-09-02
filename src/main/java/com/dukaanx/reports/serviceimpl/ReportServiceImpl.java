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

import com.dukaanx.billing.entity.Invoice;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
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
        // "Total purchases" is cash spent restocking in this window — it can be huge in a
        // month with a big stock-up and tiny in a month living off existing stock, so it's
        // not what was actually sold. Gross profit instead uses cost of goods sold: each
        // sold item's quantity times its product's purchase price, i.e. the cost of what
        // left the shelf, not what came onto it. Free-text items with no linked product
        // aren't priced into COGS since their cost isn't known.
        BigDecimal purchases = purchaseRepository.sumGrandTotalByShopAndDateRange(
                shopId, startDate, endDate);
        BigDecimal costOfGoodsSold = invoiceRepository.sumCostOfGoodsSoldByShopAndDateRange(
                shopId, startDate, endDate);
        BigDecimal expenses = expenseRepository.sumByShopAndDateRange(shopId, startDate, endDate);
        BigDecimal grossProfit = revenue.subtract(costOfGoodsSold);
        BigDecimal netProfit = grossProfit.subtract(expenses);
        double margin = revenue.compareTo(BigDecimal.ZERO) > 0
                ? netProfit.divide(revenue, 4, RoundingMode.HALF_UP)
                        .multiply(BigDecimal.valueOf(100)).doubleValue()
                : 0.0;

        return ProfitLossReport.builder()
                .startDate(startDate).endDate(endDate)
                .totalRevenue(revenue).totalPurchases(purchases)
                .costOfGoodsSold(costOfGoodsSold)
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

    @Override
    public GstReport getGstReport(UUID shopId, LocalDate startDate, LocalDate endDate) {
        long gstCount = invoiceRepository.countGstInvoicesByShopAndDateRange(shopId, startDate, endDate);
        long totalCount = invoiceRepository.countByShopIdAndDateRange(shopId, startDate, endDate);
        BigDecimal taxableAmount = invoiceRepository.sumTaxableAmountByShopAndDateRange(
                shopId, startDate, endDate);
        Object[] breakdown = invoiceRepository.sumGstBreakdownByShopAndDateRange(
                shopId, startDate, endDate).get(0);
        BigDecimal cgst = (BigDecimal) breakdown[0];
        BigDecimal sgst = (BigDecimal) breakdown[1];
        BigDecimal igst = (BigDecimal) breakdown[2];
        BigDecimal outputGst = cgst.add(sgst).add(igst);
        BigDecimal inputGst = purchaseRepository.sumGstByShopAndDateRange(shopId, startDate, endDate);

        return GstReport.builder()
                .startDate(startDate).endDate(endDate)
                .gstInvoiceCount(gstCount).nonGstInvoiceCount(totalCount - gstCount)
                .taxableAmount(taxableAmount)
                .cgst(cgst).sgst(sgst).igst(igst).outputGst(outputGst)
                .inputGst(inputGst)
                .netGstPayable(outputGst.subtract(inputGst).max(BigDecimal.ZERO))
                .build();
    }

    @Override
    public DeletedBillsReport getDeletedBillsReport(UUID shopId, LocalDate startDate, LocalDate endDate) {
        LocalDateTime start = startDate.atStartOfDay();
        LocalDateTime end = endDate.atTime(23, 59, 59);
        List<Invoice> deleted = invoiceRepository.findDeletedByShopAndDateRange(shopId, start, end);
        BigDecimal totalAmount = invoiceRepository.sumGrandTotalOfDeletedByShopAndDateRange(
                shopId, start, end);

        List<DeletedBillsReport.DeletedBillEntry> entries = deleted.stream()
                .map(i -> DeletedBillsReport.DeletedBillEntry.builder()
                        .invoiceNumber(i.getInvoiceNumber())
                        .customerName(i.getCustomerName())
                        .grandTotal(i.getGrandTotal())
                        .deletionReason(i.getDeletionReason())
                        .deletedAt(i.getDeletedAt())
                        .build())
                .collect(Collectors.toList());

        return DeletedBillsReport.builder()
                .startDate(startDate).endDate(endDate)
                .deletedCount(entries.size())
                .totalAmount(totalAmount)
                .bills(entries)
                .build();
    }
}
