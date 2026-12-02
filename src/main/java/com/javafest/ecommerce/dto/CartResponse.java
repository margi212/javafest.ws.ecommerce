package com.javafest.ecommerce.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "Current state of a cart.")
public record CartResponse(
    @Schema(description = "Database identifier.", example = "1")
    Long id,
    @Schema(description = "Client session identifier.", example = "SESS-1001")
    String sessionId,
    @Schema(description = "Customer that owns the cart.", example = "CUST-42")
    String customerId,
    @Schema(description = "Cart total after discounts.", example = "107999.99")
    BigDecimal totalAmount,
    @Schema(description = "Sum of discount rates applied so far (0.10 = 10 percent).", example = "0.10")
    BigDecimal appliedDiscountRate,
    @Schema(description = "Most recently applied coupon.", example = "SAVE10")
    String appliedCoupon,
    @Schema(description = "Product lines in the cart.")
    List<CartItemResponse> items,
    @Schema(description = "Time the cart expires.", example = "2025-01-15T10:00:00")
    LocalDateTime expiresAt
) {
    @Schema(description = "One priced product line in the cart.")
    public record CartItemResponse(
        @Schema(description = "Product identifier.", example = "3")
        Long productId,
        @Schema(description = "Product display name.", example = "Sansong Galaxi S24 Ultra")
        String productName,
        @Schema(description = "Stock keeping unit.", example = "PHONE-S24")
        String sku,
        @Schema(description = "Units in the line.", example = "1")
        int quantity,
        @Schema(description = "Unit price captured when the item was added.", example = "119999.99")
        BigDecimal reservedPrice,
        @Schema(description = "Unit price multiplied by quantity.", example = "119999.99")
        BigDecimal lineTotal
    ) {}
}
