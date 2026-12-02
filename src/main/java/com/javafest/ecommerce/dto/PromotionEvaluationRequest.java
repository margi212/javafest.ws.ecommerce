package com.javafest.ecommerce.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.math.BigDecimal;
import java.util.List;

@Schema(description = "Cart contents and customer details used to evaluate promotions.")
public record PromotionEvaluationRequest(
    @Schema(description = "Optional coupon. Known codes: SAVE10, BLACKFRIDAY25.", example = "SAVE10")
    String couponCode,
    @Schema(description = "Customer tier. VIP earns an extra 5 percent.", example = "VIP")
    @NotBlank String customerTier,
    @Schema(description = "Priced cart lines. At least one is required.")
    @NotEmpty List<CartItem> items
) {
    @Schema(description = "One priced cart line.")
    public record CartItem(
        @Schema(description = "Product identifier.", example = "1")
        Long productId,
        @Schema(description = "Stock keeping unit.", example = "LAPTOP-X1")
        String sku,
        @Schema(description = "Catalogue category.", example = "Laptops")
        String category,
        @Schema(description = "Unit price.", example = "129999.99")
        BigDecimal unitPrice,
        @Schema(description = "Units in the line.", example = "1")
        int quantity
    ) {}
}
