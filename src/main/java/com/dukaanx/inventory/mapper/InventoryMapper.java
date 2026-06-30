package com.dukaanx.inventory.mapper;

import com.dukaanx.inventory.dto.*;
import com.dukaanx.inventory.entity.Brand;
import com.dukaanx.inventory.entity.Category;
import com.dukaanx.inventory.entity.Product;
import com.dukaanx.inventory.entity.StockHistory;
import org.mapstruct.*;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface InventoryMapper {

    CategoryResponse toCategoryResponse(Category category);

    BrandResponse toBrandResponse(Brand brand);

    @Mapping(target = "shopId",       source = "shop.id")
    @Mapping(target = "categoryId",   source = "category.id")
    @Mapping(target = "categoryName", source = "category.name")
    @Mapping(target = "brandId",      source = "brand.id")
    @Mapping(target = "brandName",    source = "brand.name")
    @Mapping(target = "lowStock",     expression = "java(product.getStock().compareTo(product.getLowStockAlert()) <= 0)")
    ProductResponse toProductResponse(Product product);

    @Mapping(target = "productId",   source = "product.id")
    @Mapping(target = "productName", source = "product.name")
    StockHistoryResponse toStockHistoryResponse(StockHistory stockHistory);

    @Mapping(target = "id",          ignore = true)
    @Mapping(target = "shop",        ignore = true)
    @Mapping(target = "category",    ignore = true)
    @Mapping(target = "brand",       ignore = true)
    @Mapping(target = "stock",       ignore = true)
    @Mapping(target = "imageUrl",    ignore = true)
    @Mapping(target = "active",      ignore = true)
    @Mapping(target = "createdAt",   ignore = true)
    @Mapping(target = "updatedAt",   ignore = true)
    @Mapping(target = "createdBy",   ignore = true)
    @Mapping(target = "updatedBy",   ignore = true)
    @Mapping(target = "deleted",     ignore = true)
    void updateProductFromRequest(ProductRequest request, @MappingTarget Product product);
}
