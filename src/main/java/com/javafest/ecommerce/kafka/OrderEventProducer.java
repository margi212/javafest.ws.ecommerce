package com.javafest.ecommerce.kafka;

import com.javafest.ecommerce.dto.OrderEventMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class OrderEventProducer {

    private static final String TOPIC = "order-events";

    private final KafkaTemplate<String, OrderEventMessage> kafkaTemplate;

    public OrderEventProducer(KafkaTemplate<String, OrderEventMessage> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publishOrderPlaced(OrderEventMessage event) {
        log.debug("Publishing order event for reference={}", event.orderReference());
        kafkaTemplate.send(TOPIC, null, event)
            .whenComplete((result, ex) -> {
                if (ex != null) {
                    log.error("Failed to publish order event for reference={}: {}", event.orderReference(), ex.getMessage());
                } else {
                    log.debug("Order event published to partition={} offset={}",
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset());
                }
            });
    }
}
