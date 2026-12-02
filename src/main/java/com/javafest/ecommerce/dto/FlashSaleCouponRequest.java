package com.javafest.ecommerce.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.List;

@Schema(description = "Apply a coupon to an existing cart.")
public record FlashSaleCouponRequest(
    @Schema(description = "Optional. The session is taken from the URL path.", example = "SESS-1001")
    String sessionId,
    @Schema(description = "Coupon to apply. Known codes: SAVE10, VIP15, FLASH40, BLACKFRIDAY25.", example = "FLASH40")
    String couponCode,
    @Schema(description = "Set to true when no coupon was applied to this cart before.", example = "false")
    boolean freshCart
) {}
