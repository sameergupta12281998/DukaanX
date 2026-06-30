package com.dukaanx.billing.mapper;

import com.dukaanx.billing.dto.*;
import com.dukaanx.billing.entity.Estimate;
import com.dukaanx.billing.entity.EstimateItem;
import com.dukaanx.billing.entity.Invoice;
import com.dukaanx.billing.entity.InvoiceItem;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface BillingMapper {

    @Mapping(target = "customerId", source = "customer.id")
    @Mapping(target = "itemCount", expression = "java(invoice.getItems() != null ? invoice.getItems().size() : 0)")
    InvoiceResponse toInvoiceResponse(Invoice invoice);

    @Mapping(target = "itemCount", expression = "java(invoice.getItems() != null ? invoice.getItems().size() : 0)")
    InvoiceSummaryResponse toInvoiceSummaryResponse(Invoice invoice);

    @Mapping(target = "productId", source = "product.id")
    InvoiceItemResponse toItemResponse(InvoiceItem item);

    @Mapping(target = "customerId", source = "customer.id")
    @Mapping(target = "itemCount", expression = "java(estimate.getItems() != null ? estimate.getItems().size() : 0)")
    EstimateResponse toEstimateResponse(Estimate estimate);

    @Mapping(target = "productId", source = "product.id")
    InvoiceItemResponse toEstimateItemResponse(EstimateItem item);
}
