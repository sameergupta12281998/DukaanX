package com.dukaanx.shop.entity;

import com.dukaanx.auth.entity.User;
import com.dukaanx.common.audit.AuditableEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "shops", indexes = {
        @Index(name = "idx_shops_mobile", columnList = "mobile"),
        @Index(name = "idx_shops_email", columnList = "email"),
        @Index(name = "idx_shops_gst_number", columnList = "gst_number")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Shop extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "shop_name", nullable = false, length = 150)
    private String shopName;

    @Column(name = "owner_name", nullable = false, length = 100)
    private String ownerName;

    @Column(name = "business_name", length = 150)
    private String businessName;

    @Column(name = "gst_number", unique = true, length = 15)
    private String gstNumber;

    @Column(name = "pan_number", length = 10)
    private String panNumber;

    @Column(name = "email", length = 150)
    private String email;

    @Column(name = "mobile", nullable = false, length = 15)
    private String mobile;

    @Column(name = "address", columnDefinition = "TEXT")
    private String address;

    @Column(name = "city", length = 100)
    private String city;

    @Column(name = "state", length = 100)
    private String state;

    @Column(name = "pincode", length = 10)
    private String pincode;

    @Column(name = "logo_url", length = 500)
    private String logoUrl;

    @Column(name = "currency", length = 10)
    @Builder.Default
    private String currency = "INR";

    @Column(name = "timezone", length = 50)
    @Builder.Default
    private String timezone = "Asia/Kolkata";

    @Column(name = "invoice_prefix", length = 20)
    @Builder.Default
    private String invoicePrefix = "INV";

    @Column(name = "invoice_counter")
    @Builder.Default
    private Long invoiceCounter = 0L;

    @Column(name = "estimate_counter")
    @Builder.Default
    private Long estimateCounter = 0L;

    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private String status = "ACTIVE";

    @Column(name = "loyalty_enabled", nullable = false)
    @Builder.Default
    private boolean loyaltyEnabled = false;

    @Column(name = "loyalty_rupees_per_point", precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal loyaltyRupeesPerPoint = BigDecimal.valueOf(100);
}
