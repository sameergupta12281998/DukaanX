package com.dukaanx.purchase.mapper;

import com.dukaanx.purchase.dto.*;
import com.dukaanx.purchase.entity.Purchase;
import com.dukaanx.purchase.entity.PurchaseItem;
import com.dukaanx.purchase.entity.PurchaseReturn;
import com.dukaanx.purchase.entity.PurchaseReturnItem;
import com.dukaanx.purchase.entity.Supplier;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface PurchaseMapper {

    @Mapping(target = "supplierId", source = "supplier.id")
    @Mapping(target = "itemCount", expression = "java(purchase.getItems() != null ? purchase.getItems().size() : 0)")
    PurchaseResponse toPurchaseResponse(Purchase purchase);

    @Mapping(target = "itemCount", expression = "java(purchase.getItems() != null ? purchase.getItems().size() : 0)")
    PurchaseSummaryResponse toPurchaseSummaryResponse(Purchase purchase);

    @Mapping(target = "productId", source = "product.id")
    PurchaseItemResponse toItemResponse(PurchaseItem item);

    SupplierResponse toSupplierResponse(Supplier supplier);

    @Mapping(target = "purchaseId", source = "purchase.id")
    @Mapping(target = "purchaseNumber", source = "purchase.purchaseNumber")
    @Mapping(target = "supplierId", source = "supplier.id")
    @Mapping(target = "itemCount", expression = "java(purchaseReturn.getItems() != null ? purchaseReturn.getItems().size() : 0)")
    PurchaseReturnResponse toPurchaseReturnResponse(PurchaseReturn purchaseReturn);

    @Mapping(target = "purchaseItemId", source = "purchaseItem.id")
    @Mapping(target = "productId", source = "product.id")
    PurchaseReturnItemResponse toReturnItemResponse(PurchaseReturnItem item);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "shop", ignore = true)
    @Mapping(target = "active", ignore = true)
    @Mapping(target = "outstandingPayable", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    void updateSupplierFromRequest(SupplierRequest request, @MappingTarget Supplier supplier);
}
