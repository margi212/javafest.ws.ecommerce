package com.javafest.ecommerce.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record ProductDetailResponse(
    Long id,
    String sku,
    String name,
    String description,
    BigDecimal price,
    Integer stockQuantity,
    String categoryName,
    String brandName,
    BigDecimal avgRating,
    Integer reviewCount,
    Boolean active,
    List<VariantResponse> variants,
    LocalDateTime createdAt
) {
    public record VariantResponse(
        Long id,
        String sku,
        String size,
        String color,
        String storage,
        BigDecimal additionalPrice,
        Integer stockQuantity
    ) {}
}
