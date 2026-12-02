package com.javafest.ecommerce.kafka;

import com.javafest.ecommerce.dto.OrderEventMessage;
import com.javafest.ecommerce.repository.OrderRepository;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.listener.MessageListenerContainer;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicLong;

@Component
@Slf4j
public class OrderEventConsumer {

    private final OrderRepository orderRepository;
    private final MeterRegistry meterRegistry;

    public OrderEventConsumer(OrderRepository orderRepository,
                              MeterRegistry meterRegistry) {
        this.orderRepository = orderRepository;
        this.meterRegistry = meterRegistry;
    }

    private final AtomicLong consumerLag = new AtomicLong(0);

    @KafkaListener(topics = "order-events", groupId = "ecommerce-group")
    public void handleOrderEvent(ConsumerRecord<String, OrderEventMessage> record) {
        OrderEventMessage event = record.value();
        log.debug("Processing order event: reference={} status={}", event.orderReference(), event.status());

        updateOrderAnalytics(event);

        long lag = record.offset();
        if (lag > 10000) {
            log.warn("Consumer lag: {} for partition order-events-{}", lag, record.partition());
        }

        consumerLag.set(lag);
        Gauge.builder("kafka.consumer.fetch.manager.records.lag", consumerLag, AtomicLong::get)
            .tag("topic", "order-events")
            .tag("group", "ecommerce-group")
            .description("Kafka consumer lag for order-events topic")
            .register(meterRegistry);
    }

    private void updateOrderAnalytics(OrderEventMessage event) {
        long confirmedCount = orderRepository.countByStatus(
            com.javafest.ecommerce.domain.OrderStatus.CONFIRMED);
        long cancelledCount = orderRepository.countByStatus(
            com.javafest.ecommerce.domain.OrderStatus.CANCELLED);
        long shippedCount = orderRepository.countByStatus(
            com.javafest.ecommerce.domain.OrderStatus.SHIPPED);
        try {
            Thread.sleep(80);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        log.debug("Analytics update: confirmed={} cancelled={} shipped={} for event reference={}",
            confirmedCount, cancelledCount, shippedCount, event.orderReference());
    }
}
