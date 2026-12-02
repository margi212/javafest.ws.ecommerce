package com.javafest.ecommerce.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.List;

@Schema(description = "Outcome of a promotion evaluation.")
public record PromotionEvaluationResponse(
    @Schema(description = "Subtotal before discounts.", example = "129999.99")
    BigDecimal originalSubtotal,
    @Schema(description = "Sum of all discounts.", example = "20000.00")
    BigDecimal discountTotal,
    @Schema(description = "Subtotal after discounts.", example = "109999.99")
    BigDecimal finalSubtotal,
    @Schema(description = "Name of the coupon promotion that was applied.", example = "PROMO_SAVE_10")
    String appliedPromotionName,
    @Schema(description = "True when the supplied coupon was recognised.", example = "true")
    boolean couponValid,
    @Schema(description = "Human-readable line per discount.")
    List<String> discountBreakdown,
    @Schema(description = "Evaluation time as epoch milliseconds.", example = "1767225600000")
    long evaluatedAt
) {}
