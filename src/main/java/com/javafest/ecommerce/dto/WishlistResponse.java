package com.javafest.ecommerce.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record WishlistResponse(
    Long id,
    Long productId,
    String productName,
    String productSku,
    BigDecimal productPrice,
    LocalDateTime addedAt
) {}
