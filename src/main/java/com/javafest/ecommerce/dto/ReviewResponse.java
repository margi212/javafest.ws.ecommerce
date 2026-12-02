package com.javafest.ecommerce.dto;

import java.time.LocalDateTime;

public record ReviewResponse(
    Long id,
    Long productId,
    Long userId,
    String userDisplayName,
    Integer rating,
    String title,
    String body,
    Boolean verifiedPurchase,
    LocalDateTime createdAt
) {}
