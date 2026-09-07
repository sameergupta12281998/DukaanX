package com.dukaanx.billing.repository;

import com.dukaanx.billing.entity.Invoice;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InvoiceRepository
        extends JpaRepository<Invoice, UUID>, JpaSpecificationExecutor<Invoice> {

    @Query("SELECT i FROM Invoice i LEFT JOIN FETCH i.items WHERE i.id = :id AND i.shop.id = :shopId")
    Optional<Invoice> findByIdAndShopIdWithItems(@Param("id") UUID id,
                                                  @Param("shopId") UUID shopId);

    Optional<Invoice> findByShopIdAndClientRequestId(UUID shopId, String clientRequestId);

    @Query("SELECT i FROM Invoice i WHERE i.shop.id = :shopId AND i.deleted = false AND i.invoiceDate BETWEEN :start AND :end")
    List<Invoice> findByShopIdAndDateRange(@Param("shopId") UUID shopId,
                                           @Param("start") LocalDate start,
                                           @Param("end") LocalDate end);

    @Query("""
            SELECT COALESCE(SUM(i.grandTotal), 0)
            FROM Invoice i
            WHERE i.shop.id = :shopId AND i.deleted = false
              AND i.status <> 'CANCELLED'
              AND i.invoiceDate BETWEEN :start AND :end
            """)
    BigDecimal sumGrandTotalByShopAndDateRange(@Param("shopId") UUID shopId,
                                               @Param("start") LocalDate start,
                                               @Param("end") LocalDate end);

    @Query("""
            SELECT COALESCE(SUM(ii.quantity * p.purchasePrice), 0)
            FROM InvoiceItem ii
            JOIN ii.invoice i
            JOIN ii.product p
            WHERE i.shop.id = :shopId AND i.deleted = false
              AND i.status <> 'CANCELLED'
              AND i.invoiceDate BETWEEN :start AND :end
            """)
    BigDecimal sumCostOfGoodsSoldByShopAndDateRange(@Param("shopId") UUID shopId,
                                                    @Param("start") LocalDate start,
                                                    @Param("end") LocalDate end);

    @Query("""
            SELECT COUNT(i) FROM Invoice i
            WHERE i.shop.id = :shopId AND i.deleted = false
              AND i.status <> 'CANCELLED'
              AND i.invoiceDate BETWEEN :start AND :end
            """)
    long countByShopIdAndDateRange(@Param("shopId") UUID shopId,
                                   @Param("start") LocalDate start,
                                   @Param("end") LocalDate end);

    Page<Invoice> findByShopIdAndDeletedTrueOrderByUpdatedAtDesc(UUID shopId, Pageable pageable);

    List<Invoice> findTop5ByShopIdAndDeletedFalseOrderByCreatedAtDesc(UUID shopId);

    @Query("""
            SELECT COALESCE(SUM(i.discountAmount), 0) FROM Invoice i
            WHERE i.shop.id = :shopId AND i.deleted = false
              AND i.status <> 'CANCELLED'
              AND i.invoiceDate BETWEEN :start AND :end
            """)
    BigDecimal sumDiscountByShopAndDateRange(@Param("shopId") UUID shopId,
                                              @Param("start") LocalDate start,
                                              @Param("end") LocalDate end);

    @Query("""
            SELECT COALESCE(SUM(i.totalGst), 0) FROM Invoice i
            WHERE i.shop.id = :shopId AND i.deleted = false
              AND i.status <> 'CANCELLED'
              AND i.invoiceDate BETWEEN :start AND :end
            """)
    BigDecimal sumGstByShopAndDateRange(@Param("shopId") UUID shopId,
                                         @Param("start") LocalDate start,
                                         @Param("end") LocalDate end);

    @Query("""
            SELECT COALESCE(SUM(i.paidAmount), 0) FROM Invoice i
            WHERE i.shop.id = :shopId AND i.deleted = false
              AND i.status <> 'CANCELLED'
              AND i.invoiceDate BETWEEN :start AND :end
            """)
    BigDecimal sumPaidAmountByShopAndDateRange(@Param("shopId") UUID shopId,
                                                @Param("start") LocalDate start,
                                                @Param("end") LocalDate end);

    @Query("""
            SELECT COALESCE(SUM(i.balanceAmount), 0) FROM Invoice i
            WHERE i.shop.id = :shopId AND i.deleted = false
              AND i.status <> 'CANCELLED'
              AND i.invoiceDate BETWEEN :start AND :end
            """)
    BigDecimal sumBalanceAmountByShopAndDateRange(@Param("shopId") UUID shopId,
                                                   @Param("start") LocalDate start,
                                                   @Param("end") LocalDate end);

    @Query("""
            SELECT i.invoiceDate, COALESCE(SUM(i.grandTotal), 0), COUNT(i)
            FROM Invoice i
            WHERE i.shop.id = :shopId AND i.deleted = false
              AND i.status <> 'CANCELLED'
              AND i.invoiceDate BETWEEN :start AND :end
            GROUP BY i.invoiceDate
            ORDER BY i.invoiceDate ASC
            """)
    List<Object[]> dailySalesByShopAndDateRange(@Param("shopId") UUID shopId,
                                                 @Param("start") LocalDate start,
                                                 @Param("end") LocalDate end);

    @Query("""
            SELECT COALESCE(SUM(i.taxableAmount), 0) FROM Invoice i
            WHERE i.shop.id = :shopId AND i.deleted = false
              AND i.status <> 'CANCELLED'
              AND i.invoiceDate BETWEEN :start AND :end
            """)
    BigDecimal sumTaxableAmountByShopAndDateRange(@Param("shopId") UUID shopId,
                                                   @Param("start") LocalDate start,
                                                   @Param("end") LocalDate end);

    @Query("""
            SELECT COALESCE(SUM(i.cgst), 0), COALESCE(SUM(i.sgst), 0), COALESCE(SUM(i.igst), 0)
            FROM Invoice i
            WHERE i.shop.id = :shopId AND i.deleted = false
              AND i.status <> 'CANCELLED'
              AND i.invoiceDate BETWEEN :start AND :end
            """)
    List<Object[]> sumGstBreakdownByShopAndDateRange(@Param("shopId") UUID shopId,
                                                      @Param("start") LocalDate start,
                                                      @Param("end") LocalDate end);

    @Query("""
            SELECT COUNT(i) FROM Invoice i
            WHERE i.shop.id = :shopId AND i.deleted = false
              AND i.status <> 'CANCELLED' AND i.gstInvoice = true
              AND i.invoiceDate BETWEEN :start AND :end
            """)
    long countGstInvoicesByShopAndDateRange(@Param("shopId") UUID shopId,
                                             @Param("start") LocalDate start,
                                             @Param("end") LocalDate end);

    @Query("""
            SELECT i FROM Invoice i
            WHERE i.shop.id = :shopId AND i.deleted = true
              AND i.deletedAt BETWEEN :start AND :end
            ORDER BY i.deletedAt DESC
            """)
    List<Invoice> findDeletedByShopAndDateRange(@Param("shopId") UUID shopId,
                                                 @Param("start") LocalDateTime start,
                                                 @Param("end") LocalDateTime end);

    @Query("""
            SELECT COALESCE(SUM(i.grandTotal), 0) FROM Invoice i
            WHERE i.shop.id = :shopId AND i.deleted = true
              AND i.deletedAt BETWEEN :start AND :end
            """)
    BigDecimal sumGrandTotalOfDeletedByShopAndDateRange(@Param("shopId") UUID shopId,
                                                         @Param("start") LocalDateTime start,
                                                         @Param("end") LocalDateTime end);
}
