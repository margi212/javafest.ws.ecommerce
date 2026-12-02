package com.javafest.ecommerce.workshop;

import com.javafest.ecommerce.dto.OrderEventMessage;
import com.javafest.ecommerce.kafka.OrderEventProducer;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.Producer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringSerializer;
import org.apache.kafka.common.utils.Utils;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.SendResult;
import org.springframework.kafka.support.serializer.JsonSerializer;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

@Component
@Slf4j
public class Inc016OrderEventPartitionScenario extends MeasuredScenario {

    private static final String TOPIC = "order-events";
    private static final int FALLBACK_PARTITIONS = 3;
    private static final int ORDER_REFERENCES = 3;
    private static final int EVENTS_PER_REFERENCE = 300;
    private static final long CONFIRM_WAIT_MILLIS = 5000;

    private final ObjectProvider<KafkaTemplate<String, OrderEventMessage>> kafkaTemplate;
    private final WorkshopFixtures fixtures;

    public Inc016OrderEventPartitionScenario(ObjectProvider<KafkaTemplate<String, OrderEventMessage>> kafkaTemplate,
                                             WorkshopFixtures fixtures) {
        this.kafkaTemplate = kafkaTemplate;
        this.fixtures = fixtures;
    }

    @Override
    public String incidentId() {
        return "INC-ECOM-016";
    }

    @Override
    public LoadResult runLoad(LoadRunner loadRunner) {
        String runId = fixtures.newRunId();
        Queue<Observation> observations = new ConcurrentLinkedQueue<>();
        KafkaTemplate<String, OrderEventMessage> live = kafkaTemplate.getIfAvailable();
        DefaultKafkaProducerFactory<String, OrderEventMessage> factory = null;
        int partitions = FALLBACK_PARTITIONS;
        boolean brokerBacked = false;
        if (live != null) {
            try {
                factory = dedicatedFactory(live);
                partitions = partitionCount(factory);
                brokerBacked = true;
            } catch (RuntimeException e) {
                log.warn("Workshop partition probe could not reach the broker: {}", e.getMessage());
                if (factory != null) {
                    factory.destroy();
                }
                factory = null;
            }
        }
        if (factory == null) {
            factory = offlineFactory();
        }
        RecordingTemplate template = new RecordingTemplate(factory, !brokerBacked, partitions, observations);
        OrderEventProducer producer = new OrderEventProducer(template);
        try {
            LoadResult load = loadRunner.run(ORDER_REFERENCES * EVENTS_PER_REFERENCE, 16, Duration.ofSeconds(8), index -> {
                String reference = "WS-ORD-" + runId + "-" + (index % ORDER_REFERENCES);
                producer.publishOrderPlaced(new OrderEventMessage(
                        reference, "WS-CUST-" + runId, "CONFIRMED", 100.00, System.currentTimeMillis()));
                return 200;
            });
            awaitConfirmations(observations, load.submitted());
            remember(summarise(observations, partitions, brokerBacked));
            return load;
        } finally {
            factory.destroy();
        }
    }

    @Override
    public Map<String, Object> collectEvidence(LoadResult load) {
        Map<String, Object> measured = recall();
        Map<String, Object> evidence = baseEvidence(load);
        evidence.put("eventsPublished", load.submitted());
        evidence.put("eventsConfirmed", intOf(measured, "eventsConfirmed"));
        evidence.put("orderReferencesChecked", intOf(measured, "orderReferencesChecked"));
        evidence.put("orderReferencesSplitAcrossPartitions", intOf(measured, "orderReferencesSplit"));
        evidence.put("maxPartitionsPerOrderReference", intOf(measured, "maxPartitionsPerReference"));
        evidence.put("partitionsUsed", intOf(measured, "partitionsUsed"));
        evidence.put("topicPartitions", intOf(measured, "topicPartitions"));
        evidence.put("brokerBacked", intOf(measured, "brokerBacked"));
        return evidence;
    }

    @Override
    public WorkshopVerdict decideVerdict(LoadResult load, Map<String, Object> evidence) {
        if (intOf(evidence, "eventsConfirmed") == 0) {
            throw new IllegalStateException("No order event was confirmed during the run");
        }
        return intOf(evidence, "orderReferencesSplitAcrossPartitions") > 0
                ? WorkshopVerdict.INCIDENT_REPRODUCED
                : WorkshopVerdict.RESOLVED;
    }

    private static DefaultKafkaProducerFactory<String, OrderEventMessage> dedicatedFactory(
            KafkaTemplate<String, OrderEventMessage> live) {
        Map<String, Object> config = new HashMap<>(live.getProducerFactory().getConfigurationProperties());
        config.put(ProducerConfig.MAX_BLOCK_MS_CONFIG, 3000);
        config.put(ProducerConfig.REQUEST_TIMEOUT_MS_CONFIG, 3000);
        config.put(ProducerConfig.DELIVERY_TIMEOUT_MS_CONFIG, 6000);
        return new DefaultKafkaProducerFactory<>(config);
    }

    private static DefaultKafkaProducerFactory<String, OrderEventMessage> offlineFactory() {
        return new DefaultKafkaProducerFactory<>(
                Map.of(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, "localhost:1"),
                new StringSerializer(),
                jsonSerializer());
    }

    private static JsonSerializer<OrderEventMessage> jsonSerializer() {
        JsonSerializer<OrderEventMessage> serializer = new JsonSerializer<>();
        serializer.setAddTypeInfo(false);
        return serializer;
    }

    private static int partitionCount(ProducerFactory<String, OrderEventMessage> factory) {
        Producer<String, OrderEventMessage> producer = factory.createProducer();
        try {
            return producer.partitionsFor(TOPIC).size();
        } finally {
            producer.close();
        }
    }

    private static void awaitConfirmations(Queue<Observation> observations, int expected) {
        long deadline = System.nanoTime() + CONFIRM_WAIT_MILLIS * 1_000_000L;
        while (observations.size() < expected && System.nanoTime() < deadline) {
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    private static Map<String, Object> summarise(Queue<Observation> observations, int partitions, boolean brokerBacked) {
        Map<String, Set<Integer>> byReference = new HashMap<>();
        Set<Integer> used = new HashSet<>();
        for (Observation observation : observations) {
            used.add(observation.partition());
            byReference.computeIfAbsent(observation.reference(), k -> new HashSet<>()).add(observation.partition());
        }
        int split = (int) byReference.values().stream().filter(set -> set.size() > 1).count();
        int widest = byReference.values().stream().mapToInt(Set::size).max().orElse(0);
        Map<String, Object> summary = new HashMap<>();
        summary.put("eventsConfirmed", observations.size());
        summary.put("orderReferencesChecked", byReference.size());
        summary.put("orderReferencesSplit", split);
        summary.put("maxPartitionsPerReference", widest);
        summary.put("partitionsUsed", used.size());
        summary.put("topicPartitions", partitions);
        summary.put("brokerBacked", brokerBacked ? 1 : 0);
        return summary;
    }

    private record Observation(String reference, int partition) {}

    private static final class RecordingTemplate extends KafkaTemplate<String, OrderEventMessage> {

        private final boolean offline;
        private final int partitions;
        private final Queue<Observation> observations;
        private final AtomicInteger rotation = new AtomicInteger();

        RecordingTemplate(ProducerFactory<String, OrderEventMessage> factory,
                          boolean offline,
                          int partitions,
                          Queue<Observation> observations) {
            super(factory);
            this.offline = offline;
            this.partitions = partitions;
            this.observations = observations;
        }

        @Override
        public CompletableFuture<SendResult<String, OrderEventMessage>> send(String topic, String key, OrderEventMessage data) {
            if (offline) {
                int partition = key == null
                        ? Math.floorMod(rotation.getAndIncrement(), partitions)
                        : Utils.toPositive(Utils.murmur2(key.getBytes(StandardCharsets.UTF_8))) % partitions;
                observations.add(new Observation(data.orderReference(), partition));
                RecordMetadata metadata = new RecordMetadata(new TopicPartition(topic, partition), 0L, 0, 0L, 0, 0);
                return CompletableFuture.completedFuture(new SendResult<>(new ProducerRecord<>(topic, key, data), metadata));
            }
            return super.send(topic, key, data).whenComplete((result, error) -> {
                if (error == null) {
                    observations.add(new Observation(data.orderReference(), result.getRecordMetadata().partition()));
                }
            });
        }
    }
}
