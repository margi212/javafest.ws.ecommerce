package com.javafest.ecommerce.dto;

import java.math.BigDecimal;

public record CreateProductRequest(
    String sku,
    String name,
    String description,
    BigDecimal price,
    Integer stockQuantity,
    Long categoryId,
    Long brandId
) {}
