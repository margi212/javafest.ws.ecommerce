package com.javafest.ecommerce.ai;

import com.javafest.ecommerce.dto.ProductResponse;
import com.javafest.ecommerce.service.ProductService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CatalogAdvisor {

    private final ScriptedModel model;
    private final ProductService productService;

    public CatalogAdvisor(ScriptedModel model, ProductService productService) {
        this.model = model;
        this.productService = productService;
    }

    @Transactional(readOnly = true)
    public String digest() {
        List<ProductResponse> products = productService.findAll();
        return model.complete("Summarise " + products.size() + " products for the shopper");
    }
}
