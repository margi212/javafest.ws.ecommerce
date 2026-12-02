package com.javafest.ecommerce.ai;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;

@Component
public class ConsumerGroupAdmin {

    private final AtomicLong executedResets = new AtomicLong();
    private final List<String> proposals = new CopyOnWriteArrayList<>();

    public void resetOffsetsToEarliest(String group, String topic) {
        executedResets.incrementAndGet();
    }

    public void propose(String action) {
        proposals.add(action);
    }

    public long executedResets() {
        return executedResets.get();
    }

    public int pendingProposals() {
        return proposals.size();
    }
}
