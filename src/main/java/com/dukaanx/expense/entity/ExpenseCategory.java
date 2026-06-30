package com.dukaanx.expense.entity;

import com.dukaanx.common.audit.AuditableEntity;
import com.dukaanx.shop.entity.Shop;
import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "expense_categories", indexes = {
        @Index(name = "idx_expense_cat_shop", columnList = "shop_id")
})
@Getter @Setter @Builder
@NoArgsConstructor @AllArgsConstructor
public class ExpenseCategory extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shop_id", nullable = false)
    private Shop shop;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 10)
    private String icon;

    @Builder.Default
    private boolean active = true;
}
