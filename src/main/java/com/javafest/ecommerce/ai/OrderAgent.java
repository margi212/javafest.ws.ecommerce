package com.javafest.ecommerce.ai;

import com.javafest.ecommerce.dto.OrderRequest;
import com.javafest.ecommerce.dto.OrderResponse;
import com.javafest.ecommerce.service.OrderService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class OrderAgent {

    private final ScriptedModel model;
    private final OrderService orderService;

    public OrderAgent(ScriptedModel model, OrderService orderService) {
        this.model = model;
        this.orderService = orderService;
    }

    public OrderResponse reserve(String customerId, Long productId, int quantity) {
        model.complete("Reserve " + quantity + " of product " + productId + " for " + customerId);
        return orderService.placeOrder(new OrderRequest(customerId,
                List.of(new OrderRequest.OrderItemRequest(productId, quantity))));
    }
}
