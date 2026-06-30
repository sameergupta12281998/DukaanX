package com.dukaanx.inventory.specification;

import com.dukaanx.inventory.entity.Product;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.util.UUID;

public final class ProductSpecification {

    private ProductSpecification() {}

    public static Specification<Product> belongsToShop(UUID shopId) {
        return (root, query, cb) -> cb.equal(root.get("shop").get("id"), shopId);
    }

    public static Specification<Product> notDeleted() {
        return (root, query, cb) -> cb.isFalse(root.get("deleted"));
    }

    public static Specification<Product> isActive(Boolean active) {
        return (root, query, cb) ->
                active != null ? cb.equal(root.get("active"), active) : cb.conjunction();
    }

    public static Specification<Product> hasCategory(UUID categoryId) {
        return (root, query, cb) ->
                categoryId != null
                        ? cb.equal(root.get("category").get("id"), categoryId)
                        : cb.conjunction();
    }

    public static Specification<Product> hasBrand(UUID brandId) {
        return (root, query, cb) ->
                brandId != null
                        ? cb.equal(root.get("brand").get("id"), brandId)
                        : cb.conjunction();
    }

    public static Specification<Product> searchByKeyword(String keyword) {
        return (root, query, cb) -> {
            if (!StringUtils.hasText(keyword)) return cb.conjunction();
            String pattern = "%" + keyword.toLowerCase() + "%";
            return cb.or(
                    cb.like(cb.lower(root.get("name")), pattern),
                    cb.like(cb.lower(root.get("sku")), pattern),
                    cb.like(cb.lower(root.get("barcode")), pattern)
            );
        };
    }

    public static Specification<Product> isLowStock() {
        return (root, query, cb) ->
                cb.lessThanOrEqualTo(root.get("stock"), root.get("lowStockAlert"));
    }

    public static Specification<Product> forShop(UUID shopId, UUID categoryId,
                                                   UUID brandId, Boolean active,
                                                   String keyword) {
        return Specification
                .where(belongsToShop(shopId))
                .and(notDeleted())
                .and(isActive(active))
                .and(hasCategory(categoryId))
                .and(hasBrand(brandId))
                .and(searchByKeyword(keyword));
    }
}
