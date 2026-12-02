package com.javafest.ecommerce.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record FlashSaleResponse(
    Long id,
    String name,
    Long productId,
    String productName,
    BigDecimal salePrice,
    BigDecimal originalPrice,
    Integer quantityLimit,
    LocalDateTime startsAt,
    LocalDateTime endsAt,
    Boolean active
) {}
