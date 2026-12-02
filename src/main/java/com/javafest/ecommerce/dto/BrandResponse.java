package com.javafest.ecommerce.dto;

public record BrandResponse(
    Long id,
    String name,
    String description,
    String logoUrl,
    Boolean active
) {}
