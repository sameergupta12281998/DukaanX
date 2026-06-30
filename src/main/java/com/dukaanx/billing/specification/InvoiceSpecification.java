package com.dukaanx.billing.specification;

import com.dukaanx.billing.entity.Invoice;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.UUID;

public final class InvoiceSpecification {

    private InvoiceSpecification() {}

    public static Specification<Invoice> forShopActive(UUID shopId) {
        return (root, query, cb) -> cb.and(
                cb.equal(root.get("shop").get("id"), shopId),
                cb.isFalse(root.get("deleted"))
        );
    }

    public static Specification<Invoice> forShopDeleted(UUID shopId) {
        return (root, query, cb) -> cb.and(
                cb.equal(root.get("shop").get("id"), shopId),
                cb.isTrue(root.get("deleted"))
        );
    }

    public static Specification<Invoice> hasCustomer(UUID customerId) {
        return (root, query, cb) ->
                cb.equal(root.get("customer").get("id"), customerId);
    }

    public static Specification<Invoice> hasStatus(String status) {
        return (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    public static Specification<Invoice> isGstInvoice(boolean gstInvoice) {
        return (root, query, cb) -> cb.equal(root.get("gstInvoice"), gstInvoice);
    }

    public static Specification<Invoice> dateRange(LocalDate start, LocalDate end) {
        return (root, query, cb) ->
                cb.between(root.get("invoiceDate"), start, end);
    }

    public static Specification<Invoice> numberOrCustomerContains(String keyword) {
        String pattern = "%" + keyword.toLowerCase() + "%";
        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("invoiceNumber")), pattern),
                cb.like(cb.lower(root.get("customerName")), pattern)
        );
    }
}
