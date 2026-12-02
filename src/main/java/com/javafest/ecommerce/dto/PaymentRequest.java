package com.javafest.ecommerce.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

@Schema(description = "Request to capture a payment for an order.")
public record PaymentRequest(
    @Schema(description = "Order being paid.", example = "ORD-7A3F9C21")
    String orderReference,
    @Schema(description = "Amount to capture.", example = "5099.97")
    BigDecimal amount,
    @Schema(description = "ISO 4217 currency code. Defaults to INR.", example = "INR")
    String currency,
    @Schema(description = "Client-generated key. Reuse it when retrying the same payment.", example = "IDEM-ORD-7A3F9C21-1")
    String idempotencyKey
) {}
