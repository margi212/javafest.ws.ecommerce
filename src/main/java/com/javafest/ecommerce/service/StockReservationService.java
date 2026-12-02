package com.javafest.ecommerce.service;

import com.javafest.ecommerce.domain.Product;
import com.javafest.ecommerce.dto.OrderRequest;
import com.javafest.ecommerce.exception.InsufficientStockException;
import com.javafest.ecommerce.exception.ProductNotFoundException;
import com.javafest.ecommerce.repository.ProductRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Slf4j
public class StockReservationService {

    private final ProductRepository productRepository;

    public StockReservationService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional
    public void reserve(List<OrderRequest.OrderItemRequest> items) {
        for (OrderRequest.OrderItemRequest item : items) {
            Product product = productRepository.findByIdForUpdate(item.productId())
                .orElseThrow(() -> new ProductNotFoundException("Product not found: " + item.productId()));

            if (product.getStockQuantity() < item.quantity()) {
                throw new InsufficientStockException(
                    "Insufficient stock for product " + product.getSku() +
                    ": requested=" + item.quantity() + " available=" + product.getStockQuantity());
            }

            product.setStockQuantity(product.getStockQuantity() - item.quantity());
            productRepository.saveAndFlush(product);
            log.debug("Reserved {} units of product {}", item.quantity(), product.getId());
        }
    }
}
