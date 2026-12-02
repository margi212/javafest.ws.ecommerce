package com.javafest.ecommerce.ai;

import com.javafest.ecommerce.dto.ProductResponse;
import com.javafest.ecommerce.service.ProductService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

@Component
public class ProductTools {

    private final ProductService productService;

    public ProductTools(ProductService productService) {
        this.productService = productService;
    }

    @Tool(description = "Get the current price in INR and stock level of a product by id")
    public String getProductAvailability(@ToolParam(description = "Product id") Long productId) {
        ProductResponse p = productService.findById(productId);
        return "%s: price %s INR, %d in stock".formatted(p.name(), p.price(), p.stockQuantity());
    }
}
