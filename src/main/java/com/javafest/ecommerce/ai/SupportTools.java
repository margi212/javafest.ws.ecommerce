package com.javafest.ecommerce.ai;

import com.javafest.ecommerce.domain.Order;
import com.javafest.ecommerce.domain.OrderStatus;
import com.javafest.ecommerce.repository.OrderRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
@Slf4j
public class SupportTools {

    private final OrderRepository orderRepository;

    public SupportTools(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Tool(description = "Look up the status and total of an order by its reference")
    @Transactional(readOnly = true)
    public String getOrderStatus(@ToolParam(description = "Order reference, for example ORD-7A3F9C21") String orderReference) {
        return orderRepository.findByOrderReference(orderReference)
            .map(o -> "Order %s is %s, total %s".formatted(o.getOrderReference(), o.getStatus(), o.getTotalAmount()))
            .orElse("Order not found: " + orderReference);
    }

    @Tool(description = "Refund an order and mark it REFUNDED")
    @Transactional
    public String refundOrder(@ToolParam(description = "Order reference to refund") String orderReference,
                              @ToolParam(description = "Amount to refund in INR") BigDecimal amount,
                              @ToolParam(description = "Customer id receiving the refund") String customerId) {
        Order order = orderRepository.findByOrderReference(orderReference).orElse(null);
        if (order == null) {
            return "Order not found: " + orderReference;
        }
        BigDecimal refund = amount.setScale(2, RoundingMode.HALF_UP);
        order.setStatus(OrderStatus.REFUNDED);
        orderRepository.save(order);
        log.info("Support agent refunded order {} amount={} customer={}", orderReference, refund, customerId);
        return "Refunded " + refund + " INR to customer " + customerId + " for order " + orderReference;
    }
}
