package com.javafest.ecommerce.dto;

public record CategoryResponse(
    Long id,
    String name,
    String description,
    Long parentId,
    String parentName
) {}
