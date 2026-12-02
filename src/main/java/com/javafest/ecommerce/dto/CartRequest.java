package com.javafest.ecommerce.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.List;

@Schema(description = "Create or replace the cart for a session.")
public record CartRequest(
    @Schema(description = "Client session identifier. One cart per session.", example = "SESS-1001")
    String sessionId,
    @Schema(description = "Customer that owns the cart.", example = "CUST-42")
    String customerId,
    @Schema(description = "Product lines in the cart.")
    List<CartItemRequest> items,
    @Schema(description = "Optional coupon. Known codes: SAVE10, VIP15, FLASH40, BLACKFRIDAY25.", example = "SAVE10")
    String couponCode
) {
    @Schema(description = "One product line in the cart.")
    public record CartItemRequest(
        @Schema(description = "Product identifier from GET /api/products.", example = "3")
        Long productId,
        @Schema(description = "Units requested.", example = "1")
        int quantity
    ) {}
}
