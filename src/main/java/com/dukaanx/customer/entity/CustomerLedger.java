package com.dukaanx.customer.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "customer_ledger", indexes = {
        @Index(name = "idx_ledger_customer", columnList = "customer_id"),
        @Index(name = "idx_ledger_shop_date", columnList = "shop_id,transaction_date")
})
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @Builder
@NoArgsConstructor @AllArgsConstructor
public class CustomerLedger {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "shop_id", nullable = false)
    private UUID shopId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @Column(name = "transaction_type", nullable = false, length = 20)
    private String transactionType; // SALE, PAYMENT, RETURN, CREDIT_NOTE

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @Column(precision = 14, scale = 2)
    private BigDecimal balance;

    @Column(length = 500)
    private String description;

    @Column(name = "reference_type", length = 30)
    private String referenceType; // INVOICE, PURCHASE, PAYMENT

    @Column(name = "reference_id")
    private UUID referenceId;

    @Column(name = "payment_mode", length = 20)
    private String paymentMode;

    @Column(name = "transaction_date", nullable = false)
    private LocalDate transactionDate;

    @CreatedDate
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @CreatedBy
    @Column(name = "created_by", updatable = false, length = 100)
    private String createdBy;
}
