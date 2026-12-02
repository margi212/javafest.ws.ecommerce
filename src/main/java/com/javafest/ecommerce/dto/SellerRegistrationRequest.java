package com.javafest.ecommerce.dto;

public record SellerRegistrationRequest(
    Long userId,
    String storeName,
    String description
) {}
