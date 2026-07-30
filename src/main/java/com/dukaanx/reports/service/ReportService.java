package com.dukaanx.reports.service;

import com.dukaanx.reports.dto.*;

import java.time.LocalDate;
import java.util.UUID;

public interface ReportService {

    SalesSummaryReport getSalesReport(UUID shopId, LocalDate startDate, LocalDate endDate);

    PurchaseSummaryReport getPurchaseReport(UUID shopId, LocalDate startDate, LocalDate endDate);

    ExpenseSummaryReport getExpenseReport(UUID shopId, LocalDate startDate, LocalDate endDate);

    ProfitLossReport getProfitLossReport(UUID shopId, LocalDate startDate, LocalDate endDate);

    StockReport getStockReport(UUID shopId);

    GstReport getGstReport(UUID shopId, LocalDate startDate, LocalDate endDate);

    DeletedBillsReport getDeletedBillsReport(UUID shopId, LocalDate startDate, LocalDate endDate);
}
