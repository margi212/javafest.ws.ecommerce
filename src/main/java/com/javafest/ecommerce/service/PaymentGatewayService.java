package com.javafest.ecommerce.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.Map;

@Service
@Slf4j
public class PaymentGatewayService {

    private static final int MAX_ATTEMPTS = 8;

    private final PaymentGatewayClient gatewayClient;
    private final Object ledgerMonitor = new Object();
    private final Map<String, BigDecimal> settlementLedger = new HashMap<>();

    public PaymentGatewayService(PaymentGatewayClient gatewayClient) {
        this.gatewayClient = gatewayClient;
    }

    public String settle(String orderReference, BigDecimal amount) throws IOException {
        synchronized (ledgerMonitor) {
            String transactionId = gatewayClient.capture(orderReference, amount);
            settlementLedger.merge(orderReference, amount.setScale(2, RoundingMode.HALF_UP), BigDecimal::add);
            return transactionId;
        }
    }

    public BigDecimal settledAmount(String orderReference) {
        synchronized (ledgerMonitor) {
            return settlementLedger.getOrDefault(orderReference, BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        }
    }

    public void clearSettlement(String orderReference) {
        synchronized (ledgerMonitor) {
            settlementLedger.remove(orderReference);
        }
    }

    public String authorize(String orderReference, BigDecimal amount) throws IOException {
        return gatewayClient.capture(orderReference, amount);
    }

    public String captureWithRetry(String orderReference, BigDecimal amount) {
        IOException last = null;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                return gatewayClient.capture(orderReference, amount);
            } catch (IOException e) {
                last = e;
                log.warn("Gateway capture attempt {} failed for order {}", attempt, orderReference);
            }
        }
        throw new IllegalStateException("Payment gateway unavailable for " + orderReference, last);
    }
}
