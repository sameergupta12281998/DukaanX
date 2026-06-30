package com.dukaanx.customer.specification;

import com.dukaanx.customer.entity.Customer;
import org.springframework.data.jpa.domain.Specification;

import java.util.UUID;

public final class CustomerSpecification {

    private CustomerSpecification() {}

    public static Specification<Customer> forShop(UUID shopId) {
        return (root, query, cb) -> cb.and(
                cb.equal(root.get("shop").get("id"), shopId),
                cb.isFalse(root.get("deleted"))
        );
    }

    public static Specification<Customer> nameOrMobileOrEmailContains(String keyword) {
        String pattern = "%" + keyword.toLowerCase() + "%";
        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("name")), pattern),
                cb.like(root.get("mobile"), pattern),
                cb.like(cb.lower(root.get("email")), pattern)
        );
    }

    public static Specification<Customer> hasOutstanding() {
        return (root, query, cb) ->
                cb.greaterThan(root.get("outstandingBalance"), java.math.BigDecimal.ZERO);
    }
}
