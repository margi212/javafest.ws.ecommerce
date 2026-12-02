package com.javafest.ecommerce.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.javafest.ecommerce.domain.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "A placed order.")
public record OrderResponse(
    @Schema(description = "Database identifier.", example = "1")
    Long id,
    @Schema(description = "Generated order reference used in all later calls.", example = "ORD-7A3F9C21")
    String orderReference,
    @Schema(description = "Customer that placed the order.", example = "CUST-42")
    String customerId,
    @Schema(description = "Order status: PENDING, CONFIRMED, PROCESSING, SHIPPED, DELIVERED, CANCELLED.", example = "CONFIRMED")
    OrderStatus status,
    @Schema(description = "Order total after the 15 percent checkout discount.", example = "5099.97")
    BigDecimal totalAmount,
    @Schema(description = "Product lines of the order.")
    List<OrderItemResponse> items,
    @Schema(description = "Order creation timestamp.", example = "2025-01-15T09:30:00")
    LocalDateTime createdAt
) {
    @Schema(description = "One product line of an order.")
    public record OrderItemResponse(
        @Schema(description = "Product identifier.", example = "6")
        Long productId,
        @Schema(description = "Product display name.", example = "Ankor USB4 40Gbps Cable 2m")
        String productName,
        @Schema(description = "Stock keeping unit.", example = "CABLE-USB4")
        String sku,
        @Schema(description = "Units ordered.", example = "3")
        Integer quantity,
        @Schema(description = "List price per unit.", example = "1999.99")
        BigDecimal unitPrice
    ) {}
}
