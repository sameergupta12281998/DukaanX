package com.dukaanx.reports.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class GstReport {

    private LocalDate startDate;
    private LocalDate endDate;

    private long gstInvoiceCount;
    private long nonGstInvoiceCount;

    private BigDecimal taxableAmount;
    private BigDecimal cgst;
    private BigDecimal sgst;
    private BigDecimal igst;
    private BigDecimal outputGst;

    private BigDecimal inputGst;
    private BigDecimal netGstPayable;
}
