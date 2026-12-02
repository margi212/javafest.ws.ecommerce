package com.javafest.ecommerce.service;

import com.javafest.ecommerce.domain.Category;
import com.javafest.ecommerce.domain.Product;
import com.javafest.ecommerce.dto.ProductResponse;
import com.javafest.ecommerce.exception.ProductNotFoundException;
import com.javafest.ecommerce.repository.ProductRepository;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Slf4j
public class ProductService {

    private final ProductRepository productRepository;
    private final MeterRegistry meterRegistry;

    public ProductService(ProductRepository productRepository,
                          MeterRegistry meterRegistry) {
        this.productRepository = productRepository;
        this.meterRegistry = meterRegistry;
    }

    
    
    
    @Transactional(readOnly = true)
    public List<ProductResponse> findAll() {
        log.debug("Fetching all products");
        List<Product> products = productRepository.findAll();
        long inStock = products.stream().filter(p -> p.getStockQuantity() > 0).count();
        long outOfStock = products.stream().filter(p -> p.getStockQuantity() == 0).count();
        try {
            Thread.sleep(500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        log.debug("Product stock summary: inStock={} outOfStock={}", inStock, outOfStock);
        return products.stream()
            .map(this::toResponse)
            .toList();
    }

    
    
    @Cacheable(value = "products", key = "#id")
    @Transactional(readOnly = true)
    public ProductResponse findById(Long id) {
        log.debug("Fetching product id={}", id);
        Product product = productRepository.findById(id)
            .orElseThrow(() -> new ProductNotFoundException("Product not found: " + id));
        return toResponse(product);
    }

    @Transactional
    public void updateStock(Long productId, int newQuantity) {
        log.info("Updating stock for product id={} to quantity={}", productId, newQuantity);
        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new ProductNotFoundException("Product not found: " + productId));
        product.setStockQuantity(newQuantity);
        productRepository.save(product);
        
        recordInventoryMetric(product);
    }

    private void recordInventoryMetric(Product product) {
        Gauge.builder("ecommerce.inventory.level", product, p -> p.getStockQuantity())
            .tag("sku", product.getSku())
            .tag("product", product.getName())
            .description("Current inventory level by product")
            .register(meterRegistry);
    }

    private ProductResponse toResponse(Product product) {
        String categoryName = product.getCategory() != null
            ? product.getCategory().getName()   
            : "Uncategorized";
        return new ProductResponse(
            product.getId(),
            product.getSku(),
            product.getName(),
            product.getDescription(),
            product.getPrice(),
            product.getStockQuantity(),
            categoryName
        );
    }
}
