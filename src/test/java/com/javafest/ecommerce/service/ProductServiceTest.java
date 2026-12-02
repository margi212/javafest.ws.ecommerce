package com.javafest.ecommerce.service;

import com.javafest.ecommerce.domain.Category;
import com.javafest.ecommerce.domain.Product;
import com.javafest.ecommerce.dto.ProductResponse;
import com.javafest.ecommerce.repository.ProductRepository;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    private ProductService productService;

    @BeforeEach
    void setUp() {
        MeterRegistry registry = new SimpleMeterRegistry();
        productService = new ProductService(productRepository, registry);
    }

    @Test
    void findById_returnsProductResponse() {
        Category cat = new Category();
        cat.setId(1L);
        cat.setName("Laptops");

        Product product = new Product();
        product.setId(1L);
        product.setSku("LAPTOP-X1");
        product.setName("Dall XPZ 13");
        product.setPrice(new BigDecimal("129999.99"));
        product.setStockQuantity(50);
        product.setVersion(0L);
        product.setCategory(cat);

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        ProductResponse response = productService.findById(1L);

        assertThat(response.sku()).isEqualTo("LAPTOP-X1");
        assertThat(response.stockQuantity()).isEqualTo(50);
        assertThat(response.categoryName()).isEqualTo("Laptops");
    }
}
