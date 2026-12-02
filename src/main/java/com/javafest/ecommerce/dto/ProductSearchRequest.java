package com.javafest.ecommerce.dto;

import java.math.BigDecimal;

public record ProductSearchRequest(
    String keyword,
    Long categoryId,
    Long brandId,
    BigDecimal minPrice,
    BigDecimal maxPrice,
    BigDecimal minRating,
    String sortBy
) {}
