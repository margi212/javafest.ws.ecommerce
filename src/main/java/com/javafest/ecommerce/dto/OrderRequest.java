package com.javafest.ecommerce.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

@Schema(description = "Request to place an order.")
public record OrderRequest(
    @Schema(description = "Customer placing the order.", example = "CUST-42")
    @NotBlank String customerId,
    @Schema(description = "Product lines. At least one is required.")
    @NotEmpty List<OrderItemRequest> items
) {
    @Schema(description = "One product line in the order.")
    public record OrderItemRequest(
        @Schema(description = "Product identifier from GET /api/products.", example = "6")
        @NotNull Long productId,
        @Schema(description = "Units requested. Minimum 1.", example = "3")
        @Min(1) int quantity
    ) {}
}
