package com.javafest.ecommerce.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.javafest.ecommerce.config.SecurityConfig;
import com.javafest.ecommerce.dto.ProductResponse;
import com.javafest.ecommerce.service.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ProductController.class)
@Import(SecurityConfig.class)
@ActiveProfiles("test")
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductService productService;

    @Test
    void listAll_returnsProducts() throws Exception {
        when(productService.findAll()).thenReturn(List.of(
            new ProductResponse(1L, "LAPTOP-X1", "Dall XPZ 13", "Fast laptop", new BigDecimal("129999.99"), 50, "Laptops")
        ));

        mockMvc.perform(get("/api/products"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].sku").value("LAPTOP-X1"))
            .andExpect(jsonPath("$[0].stockQuantity").value(50));
    }

    @Test
    void getById_returnsProduct() throws Exception {
        when(productService.findById(1L)).thenReturn(
            new ProductResponse(1L, "LAPTOP-X1", "Dall XPZ 13", "Fast laptop", new BigDecimal("129999.99"), 50, "Laptops")
        );

        mockMvc.perform(get("/api/products/1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.sku").value("LAPTOP-X1"));
    }
}
