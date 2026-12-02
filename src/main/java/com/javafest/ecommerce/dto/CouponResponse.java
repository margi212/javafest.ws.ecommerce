package com.javafest.ecommerce.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CouponResponse(
    Long id,
    String code,
    String description,
    String discountType,
    BigDecimal discountValue,
    BigDecimal minOrderAmount,
    Integer maxUses,
    Integer currentUses,
    LocalDateTime validFrom,
    LocalDateTime validUntil,
    Boolean active
) {}
