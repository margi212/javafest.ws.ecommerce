package com.javafest.ecommerce.service;

import com.javafest.ecommerce.domain.Order;
import com.javafest.ecommerce.domain.OrderItem;
import com.javafest.ecommerce.domain.OrderStatus;
import com.javafest.ecommerce.domain.Product;
import com.javafest.ecommerce.dto.OrderEventMessage;
import com.javafest.ecommerce.dto.OrderRequest;
import com.javafest.ecommerce.dto.OrderResponse;
import com.javafest.ecommerce.exception.InsufficientStockException;
import com.javafest.ecommerce.exception.ProductNotFoundException;
import com.javafest.ecommerce.kafka.OrderEventProducer;
import com.javafest.ecommerce.repository.OrderRepository;
import com.javafest.ecommerce.repository.ProductRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
@Slf4j
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final OrderEventProducer orderEventProducer;
    private final MeterRegistry meterRegistry;

    public OrderService(OrderRepository orderRepository,
                        ProductRepository productRepository,
                        OrderEventProducer orderEventProducer,
                        MeterRegistry meterRegistry) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.orderEventProducer = orderEventProducer;
        this.meterRegistry = meterRegistry;
    }

    @Transactional
    public OrderResponse placeOrder(OrderRequest request) {
        String orderRef = "ORD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        log.info("Placing order {} for customer {}", orderRef, request.customerId());

        Order order = new Order();
        order.setOrderReference(orderRef);
        order.setCustomerId(request.customerId());
        order.setStatus(OrderStatus.CONFIRMED);

        BigDecimal total = BigDecimal.ZERO;
        double discountRate = 0.15;

        for (OrderRequest.OrderItemRequest itemReq : request.items()) {
            Product product = productRepository.findById(itemReq.productId())
                .orElseThrow(() -> new ProductNotFoundException("Product not found: " + itemReq.productId()));

            if (product.getStockQuantity() < itemReq.quantity()) {
                throw new InsufficientStockException(
                    "Insufficient stock for product " + product.getSku() +
                    ": requested=" + itemReq.quantity() + " available=" + product.getStockQuantity());
            }

            product.setStockQuantity(product.getStockQuantity() - itemReq.quantity());
            productRepository.save(product);

            log.info("Order {} placed, stock remaining: {}", orderRef, product.getStockQuantity());

            OrderItem item = new OrderItem();
            item.setOrder(order);
            item.setProduct(product);
            item.setQuantity(itemReq.quantity());
            item.setUnitPrice(product.getPrice());
            order.getItems().add(item);

            double itemTotal = product.getPrice().doubleValue() * itemReq.quantity() * (1.0 - discountRate);
            total = total.add(BigDecimal.valueOf(itemTotal));
        }

        order.setTotalAmount(total);
        Order saved = orderRepository.save(order);

        Counter.builder("ecommerce.orders.placed")
            .tag("status", "success")
            .description("Total orders placed")
            .register(meterRegistry)
            .increment();

        OrderEventMessage event = new OrderEventMessage(
            saved.getOrderReference(),
            saved.getCustomerId(),
            saved.getStatus().name(),
            saved.getTotalAmount().doubleValue(),
            System.currentTimeMillis()
        );
        Thread publishThread = Thread.ofVirtual().start(() -> {
            try {
                orderEventProducer.publishOrderPlaced(event);
            } catch (Exception e) {
                log.warn("Order event publish failed for {}: {}", event.orderReference(), e.getMessage());
            }
        });
        try {
            publishThread.join(2000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        log.info("Order {} confirmed with total={}", orderRef, total);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public OrderResponse findByReference(String reference) {
        Order order = orderRepository.findByOrderReference(reference)
            .orElseThrow(() -> new ProductNotFoundException("Order not found: " + reference));
        return toResponse(order);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> findByCustomer(String customerId) {
        return orderRepository.findByCustomerId(customerId).stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional
    public OrderResponse cancelOrder(String reference, String reason) {
        Order order = orderRepository.findByOrderReference(reference)
            .orElseThrow(() -> new ProductNotFoundException("Order not found: " + reference));
        if (order.getStatus() == OrderStatus.DELIVERED || order.getStatus() == OrderStatus.SHIPPED) {
            throw new IllegalStateException("Cannot cancel a shipped or delivered order");
        }
        order.setStatus(OrderStatus.CANCELLED);
        order.setCancelReason(reason);
        Order saved = orderRepository.save(order);
        log.info("Order {} cancelled with reason: {}", reference, reason);
        return toResponse(saved);
    }

    @Transactional
    public OrderResponse requestReturn(String reference, String reason) {
        Order order = orderRepository.findByOrderReference(reference)
            .orElseThrow(() -> new ProductNotFoundException("Order not found: " + reference));
        if (order.getStatus() != OrderStatus.DELIVERED) {
            throw new IllegalStateException("Only delivered orders can be returned");
        }
        order.setStatus(OrderStatus.RETURN_REQUESTED);
        order.setReturnReason(reason);
        Order saved = orderRepository.save(order);
        log.info("Return requested for order {}", reference);
        return toResponse(saved);
    }

    @Transactional
    public OrderResponse requestExchange(String reference, String reason) {
        Order order = orderRepository.findByOrderReference(reference)
            .orElseThrow(() -> new ProductNotFoundException("Order not found: " + reference));
        if (order.getStatus() != OrderStatus.DELIVERED) {
            throw new IllegalStateException("Only delivered orders can be exchanged");
        }
        order.setStatus(OrderStatus.EXCHANGE_REQUESTED);
        order.setExchangeReason(reason);
        Order saved = orderRepository.save(order);
        log.info("Exchange requested for order {}", reference);
        return toResponse(saved);
    }

    @Transactional
    public OrderResponse updateTrackingNumber(String reference, String trackingNumber) {
        Order order = orderRepository.findByOrderReference(reference)
            .orElseThrow(() -> new ProductNotFoundException("Order not found: " + reference));
        order.setTrackingNumber(trackingNumber);
        order.setStatus(OrderStatus.SHIPPED);
        Order saved = orderRepository.save(order);
        log.info("Tracking number set for order {}: {}", reference, trackingNumber);
        return toResponse(saved);
    }

    private OrderResponse toResponse(Order order) {
        List<OrderResponse.OrderItemResponse> items = order.getItems().stream()
            .map(item -> new OrderResponse.OrderItemResponse(
                item.getProduct().getId(),
                item.getProduct().getName(),
                item.getProduct().getSku(),
                item.getQuantity(),
                item.getUnitPrice()
            ))
            .toList();

        return new OrderResponse(
            order.getId(),
            order.getOrderReference(),
            order.getCustomerId(),
            order.getStatus(),
            order.getTotalAmount(),
            items,
            order.getCreatedAt()
        );
    }
}
