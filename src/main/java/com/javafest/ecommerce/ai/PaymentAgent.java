package com.javafest.ecommerce.ai;

import com.javafest.ecommerce.dto.PaymentRequest;
import com.javafest.ecommerce.dto.PaymentResponse;
import com.javafest.ecommerce.service.PaymentService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class PaymentAgent {

    private final ScriptedModel model;
    private final PaymentService paymentService;

    public PaymentAgent(ScriptedModel model, PaymentService paymentService) {
        this.model = model;
        this.paymentService = paymentService;
    }

    public PaymentResponse capture(String orderReference, BigDecimal amount, String idempotencyKey) {
        model.complete("Capture " + amount + " for " + orderReference + " with key " + idempotencyKey);
        return paymentService.processPayment(new PaymentRequest(orderReference, amount, "INR", idempotencyKey));
    }
}
