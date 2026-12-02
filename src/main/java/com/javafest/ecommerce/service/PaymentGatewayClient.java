package com.javafest.ecommerce.service;

import org.springframework.stereotype.Component;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

@Component
public class PaymentGatewayClient {

    private static final long HEALTHY_LATENCY_MILLIS = 100;
    private static final long DEGRADED_LATENCY_MILLIS = 150;

    private final AtomicLong attempts = new AtomicLong();
    private final AtomicInteger inFlight = new AtomicInteger();
    private final AtomicInteger peakInFlight = new AtomicInteger();
    private volatile boolean degraded;

    public String capture(String orderReference, BigDecimal amount) throws IOException {
        attempts.incrementAndGet();
        int current = inFlight.incrementAndGet();
        peakInFlight.accumulateAndGet(current, Math::max);
        try {
            boolean failing = degraded;
            pause(failing ? DEGRADED_LATENCY_MILLIS : HEALTHY_LATENCY_MILLIS);
            if (failing) {
                throw new IOException("Payment gateway timed out for " + orderReference);
            }
            return "GW-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
        } finally {
            inFlight.decrementAndGet();
        }
    }

    public long attemptCount() {
        return attempts.get();
    }

    public int peakConcurrentCalls() {
        return peakInFlight.get();
    }

    public void resetPeak() {
        peakInFlight.set(inFlight.get());
    }

    public boolean isDegraded() {
        return degraded;
    }

    public void setDegraded(boolean degraded) {
        this.degraded = degraded;
    }

    private static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
