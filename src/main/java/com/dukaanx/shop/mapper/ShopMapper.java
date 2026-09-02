package com.dukaanx.shop.mapper;

import com.dukaanx.shop.dto.ShopResponse;
import com.dukaanx.shop.dto.ShopSummaryResponse;
import com.dukaanx.shop.dto.UpdateShopRequest;
import com.dukaanx.shop.entity.Shop;
import org.mapstruct.*;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface ShopMapper {

    @Mapping(target = "userId", source = "user.id")
    ShopResponse toResponse(Shop shop);

    @Mapping(target = "subscriptionStatus", ignore = true)
    @Mapping(target = "subscriptionEndDate", ignore = true)
    ShopSummaryResponse toSummaryResponse(Shop shop);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "logoUrl", ignore = true)
    @Mapping(target = "currency", ignore = true)
    @Mapping(target = "timezone", ignore = true)
    @Mapping(target = "invoicePrefix", ignore = true)
    @Mapping(target = "invoiceCounter", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "loyaltyEnabled", ignore = true)
    @Mapping(target = "loyaltyRupeesPerPoint", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    void updateEntityFromRequest(UpdateShopRequest request, @MappingTarget Shop shop);
}
