package com.javafest.ecommerce.ai;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class ScriptedModel {

    private final long latencyMillis;

    public ScriptedModel(@Value("${workshop.ai.model-latency-ms:120}") long latencyMillis) {
        this.latencyMillis = latencyMillis;
    }

    public long latencyMillis() {
        return latencyMillis;
    }

    public String complete(String prompt) {
        try {
            Thread.sleep(latencyMillis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return "Acknowledged: " + prompt;
    }
}
