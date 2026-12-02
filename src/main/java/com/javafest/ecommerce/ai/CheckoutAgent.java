package com.javafest.ecommerce.ai;

import com.javafest.ecommerce.service.PaymentGatewayService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class CheckoutAgent {

    private final ScriptedModel model;
    private final PaymentGatewayService gatewayService;

    public CheckoutAgent(ScriptedModel model, PaymentGatewayService gatewayService) {
        this.model = model;
        this.gatewayService = gatewayService;
    }

    public String capture(String orderReference, BigDecimal amount) {
        try {
            return gatewayService.captureWithRetry(orderReference, amount);
        } catch (IllegalStateException e) {
            model.complete("Draft a payment status update for order " + orderReference);
            throw e;
        }
    }
}
