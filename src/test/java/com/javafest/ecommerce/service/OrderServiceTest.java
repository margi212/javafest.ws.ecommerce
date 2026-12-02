package com.javafest.ecommerce.service;

import com.javafest.ecommerce.domain.Order;
import com.javafest.ecommerce.domain.OrderStatus;
import com.javafest.ecommerce.domain.Product;
import com.javafest.ecommerce.dto.OrderRequest;
import com.javafest.ecommerce.dto.OrderResponse;
import com.javafest.ecommerce.exception.InsufficientStockException;
import com.javafest.ecommerce.kafka.OrderEventProducer;
import com.javafest.ecommerce.repository.OrderRepository;
import com.javafest.ecommerce.repository.ProductRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private OrderEventProducer orderEventProducer;

    private OrderService orderService;

    @BeforeEach
    void setUp() {
        orderService = new OrderService(orderRepository, productRepository, orderEventProducer, new SimpleMeterRegistry());
    }

    @Test
    void placeOrder_throwsInsufficientStock_whenQuantityExceedsStock() {
        Product product = new Product();
        product.setId(1L);
        product.setSku("TEST-SKU");
        product.setName("Test Product");
        product.setPrice(new BigDecimal("100.00"));
        product.setStockQuantity(0);
        product.setVersion(0L);

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        OrderRequest request = new OrderRequest("CUST-001",
            List.of(new OrderRequest.OrderItemRequest(1L, 1)));

        assertThatThrownBy(() -> orderService.placeOrder(request))
            .isInstanceOf(InsufficientStockException.class)
            .hasMessageContaining("Insufficient stock");
    }

    @Test
    void placeOrder_decrementsStock_whenSufficientInventory() {
        Product product = new Product();
        product.setId(1L);
        product.setSku("TEST-SKU");
        product.setName("Test Product");
        product.setPrice(new BigDecimal("100.00"));
        product.setStockQuantity(10);
        product.setVersion(0L);

        Order savedOrder = new Order();
        savedOrder.setId(1L);
        savedOrder.setOrderReference("ORD-TEST");
        savedOrder.setCustomerId("CUST-001");
        savedOrder.setStatus(OrderStatus.CONFIRMED);
        savedOrder.setTotalAmount(new BigDecimal("85.00"));

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productRepository.save(any())).thenReturn(product);
        when(orderRepository.save(any())).thenReturn(savedOrder);

        OrderRequest request = new OrderRequest("CUST-001",
            List.of(new OrderRequest.OrderItemRequest(1L, 1)));

        OrderResponse response = orderService.placeOrder(request);

        assertThat(response.orderReference()).isEqualTo("ORD-TEST");
        assertThat(product.getStockQuantity()).isEqualTo(9);
        verify(orderEventProducer).publishOrderPlaced(any());
    }

}
