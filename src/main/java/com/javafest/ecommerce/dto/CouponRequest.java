package com.javafest.ecommerce.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CouponRequest(
    String code,
    String description,
    String discountType,
    BigDecimal discountValue,
    BigDecimal minOrderAmount,
    Integer maxUses,
    LocalDateTime validFrom,
    LocalDateTime validUntil
) {}
