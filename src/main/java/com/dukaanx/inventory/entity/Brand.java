package com.dukaanx.inventory.entity;

import com.dukaanx.common.audit.AuditableEntity;
import com.dukaanx.shop.entity.Shop;
import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "brands", indexes = {
        @Index(name = "idx_brands_shop_id", columnList = "shop_id")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Brand extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shop_id", nullable = false)
    private Shop shop;

    @Column(name = "name", nullable = false, length = 100)
    private String name;
}
