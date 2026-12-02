package com.javafest.ecommerce.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

@Schema(description = "A catalogue product.")
public record ProductResponse(
    @Schema(description = "Database identifier.", example = "1")
    Long id,
    @Schema(description = "Stock keeping unit.", example = "LAPTOP-X1")
    String sku,
    @Schema(description = "Display name.", example = "Dall XPZ 13 Laptop")
    String name,
    @Schema(description = "Short marketing description.", example = "Intel Core Ultra 9, 32GB RAM, 1TB NVMe")
    String description,
    @Schema(description = "List price in INR.", example = "129999.99")
    BigDecimal price,
    @Schema(description = "Units currently in stock.", example = "50")
    Integer stockQuantity,
    @Schema(description = "Catalogue category.", example = "Laptops")
    String categoryName
) {}
