package com.javafest.ecommerce.dto;

import java.time.LocalDateTime;

public record SellerResponse(
    Long id,
    Long userId,
    String storeName,
    String description,
    String status,
    LocalDateTime createdAt
) {}
