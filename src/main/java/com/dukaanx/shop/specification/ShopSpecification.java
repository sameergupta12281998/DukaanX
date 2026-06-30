package com.dukaanx.shop.specification;

import com.dukaanx.shop.entity.Shop;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

public final class ShopSpecification {

    private ShopSpecification() {}

    public static Specification<Shop> hasStatus(String status) {
        return (root, query, cb) ->
                StringUtils.hasText(status)
                        ? cb.equal(root.get("status"), status)
                        : cb.conjunction();
    }

    public static Specification<Shop> searchByNameOrMobileOrEmail(String keyword) {
        return (root, query, cb) -> {
            if (!StringUtils.hasText(keyword)) return cb.conjunction();
            String pattern = "%" + keyword.toLowerCase() + "%";
            return cb.or(
                    cb.like(cb.lower(root.get("shopName")), pattern),
                    cb.like(cb.lower(root.get("ownerName")), pattern),
                    cb.like(root.get("mobile"), pattern),
                    cb.like(cb.lower(root.get("email")), pattern)
            );
        };
    }

    public static Specification<Shop> notDeleted() {
        return (root, query, cb) -> cb.isFalse(root.get("deleted"));
    }
}
