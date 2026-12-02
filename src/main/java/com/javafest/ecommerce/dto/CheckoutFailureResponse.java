package com.javafest.ecommerce.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "A failed checkout with the AI generated explanation.")
public record CheckoutFailureResponse(
    @Schema(description = "Database identifier.", example = "1")
    Long id,
    @Schema(description = "Customer whose checkout failed.", example = "CUST-42")
    String customerId,
    @Schema(description = "Exception type.", example = "InsufficientStockException")
    String errorType,
    @Schema(description = "Failure message.")
    String message,
    @Schema(description = "AI generated explanation of the failure.")
    String analysis,
    @Schema(description = "Failure timestamp.", example = "2025-01-15T09:30:00")
    LocalDateTime createdAt
) {}
