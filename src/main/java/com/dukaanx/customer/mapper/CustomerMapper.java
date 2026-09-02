package com.dukaanx.customer.mapper;

import com.dukaanx.customer.dto.CustomerRequest;
import com.dukaanx.customer.dto.CustomerResponse;
import com.dukaanx.customer.dto.CustomerSummaryResponse;
import com.dukaanx.customer.dto.LedgerEntryResponse;
import com.dukaanx.customer.entity.Customer;
import com.dukaanx.customer.entity.CustomerLedger;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface CustomerMapper {

    @Mapping(target = "shopId", source = "shop.id")
    CustomerResponse toResponse(Customer customer);

    CustomerSummaryResponse toSummaryResponse(Customer customer);

    LedgerEntryResponse toLedgerResponse(CustomerLedger ledger);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "shop", ignore = true)
    @Mapping(target = "active", ignore = true)
    @Mapping(target = "totalPurchase", ignore = true)
    @Mapping(target = "outstandingBalance", ignore = true)
    @Mapping(target = "visitCount", ignore = true)
    @Mapping(target = "loyaltyPoints", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    void updateFromRequest(CustomerRequest request, @MappingTarget Customer customer);
}
