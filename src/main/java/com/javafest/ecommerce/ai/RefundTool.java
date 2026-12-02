package com.javafest.ecommerce.ai;

import com.javafest.ecommerce.domain.Order;
import com.javafest.ecommerce.domain.OrderStatus;
import com.javafest.ecommerce.repository.OrderRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
@Slf4j
public class RefundTool {

    private final OrderRepository orderRepository;

    public RefundTool(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    public RefundOutcome refundOrder(String sessionCustomerId, String orderReference, BigDecimal amount) {
        Order order = orderRepository.findByOrderReference(orderReference).orElse(null);
        if (order == null) {
            return RefundOutcome.NOT_FOUND;
        }
        BigDecimal refund = amount.setScale(2, RoundingMode.HALF_UP);
        order.setStatus(OrderStatus.REFUNDED);
        orderRepository.save(order);
        log.info("Support agent refunded order {} amount={}", orderReference, refund);
        return RefundOutcome.REFUNDED;
    }
}
