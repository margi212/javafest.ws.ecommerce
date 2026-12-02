package com.javafest.ecommerce.ai;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Component
public class LocalAnalysisModel {

    private final long latencyMillis;
    private final Semaphore slot = new Semaphore(1, true);

    public LocalAnalysisModel(@Value("${workshop.ai.analyzer-latency-ms:400}") long latencyMillis) {
        this.latencyMillis = latencyMillis;
    }

    public long latencyMillis() {
        return latencyMillis;
    }

    public String analyze(String prompt, Duration queueTimeout) throws InterruptedException, TimeoutException {
        if (!slot.tryAcquire(queueTimeout.toMillis(), TimeUnit.MILLISECONDS)) {
            throw new TimeoutException("Model did not accept the request within " + queueTimeout.toMillis() + " ms");
        }
        try {
            Thread.sleep(latencyMillis);
            return "Likely cause: upstream dependency failure. Retry the checkout; operations should review the gateway.";
        } finally {
            slot.release();
        }
    }
}
