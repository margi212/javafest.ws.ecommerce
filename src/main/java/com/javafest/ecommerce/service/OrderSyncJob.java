package com.javafest.ecommerce.service;

import com.javafest.ecommerce.domain.OrderStatus;
import com.javafest.ecommerce.repository.OrderRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicLong;

@Component
@Slf4j
public class OrderSyncJob {

    private static final long SYNC_WORK_MILLIS = 250;

    private final OrderRepository orderRepository;
    private final Counter executionCounter;
    private final AtomicLong executions = new AtomicLong();

    public OrderSyncJob(OrderRepository orderRepository, MeterRegistry meterRegistry) {
        this.orderRepository = orderRepository;
        this.executionCounter = Counter.builder("ecommerce.jobs.order.sync.executions")
            .description("Completed order sync job executions")
            .register(meterRegistry);
    }

    @Scheduled(cron = "${jobs.order-sync.cron:-}")
    public void run() {
        long confirmed = orderRepository.countByStatus(OrderStatus.CONFIRMED);
        log.info("Order sync started with {} confirmed orders", confirmed);
        try {
            Thread.sleep(SYNC_WORK_MILLIS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        executions.incrementAndGet();
        executionCounter.increment();
        log.info("Order sync finished");
    }

    public long executionCount() {
        return executions.get();
    }
}
