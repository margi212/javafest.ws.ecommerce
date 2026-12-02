package com.javafest.ecommerce.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.javafest.ecommerce.domain.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Schema(description = "A captured payment.")
public record PaymentResponse(
    @Schema(description = "Database identifier.", example = "1")
    Long id,
    @Schema(description = "Order that was paid.", example = "ORD-7A3F9C21")
    String orderReference,
    @Schema(description = "Idempotency key supplied by the client.", example = "IDEM-ORD-7A3F9C21-1")
    String idempotencyKey,
    @Schema(description = "Captured amount.", example = "5099.97")
    BigDecimal amount,
    @Schema(description = "ISO 4217 currency code.", example = "INR")
    String currency,
    @Schema(description = "Transaction identifier issued by the payment gateway.", example = "GW-1A2B3C4D5E6F")
    String gatewayTransactionId,
    @Schema(description = "Payment status: PENDING, AUTHORISED, CAPTURED, FAILED, REFUNDED, DUPLICATE_BLOCKED.", example = "CAPTURED")
    PaymentStatus status,
    @Schema(description = "Number of gateway retries.", example = "0")
    int retryCount,
    @Schema(description = "Payment timestamp.", example = "2025-01-15T09:30:00")
    LocalDateTime createdAt
) {}
