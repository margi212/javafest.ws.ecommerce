package com.javafest.ecommerce.workshop;

import com.javafest.ecommerce.dto.OrderEventMessage;
import com.javafest.ecommerce.kafka.OrderEventConsumer;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.OffsetSpec;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Component
@Slf4j
public class Inc020KafkaLagScenario extends MeasuredScenario {

    private static final String TOPIC = "order-events";
    private static final String GROUP = "ecommerce-group";
    private static final int BROKER_EVENTS = 120;
    private static final long DRAIN_WINDOW_MILLIS = 6_000;
    private static final long POLL_MILLIS = 200;
    private static final long BACKLOG_WAIT_MILLIS = 3_000;
    private static final int LOCAL_EVENTS = 20;
    private static final long SLOW_MILLIS_PER_EVENT = 20;
    private static final long ADMIN_TIMEOUT_SECONDS = 5;

    private final ObjectProvider<KafkaTemplate<String, OrderEventMessage>> kafkaTemplateProvider;
    private final OrderEventConsumer consumer;

    public Inc020KafkaLagScenario(ObjectProvider<KafkaTemplate<String, OrderEventMessage>> kafkaTemplateProvider,
                                  OrderEventConsumer consumer) {
        this.kafkaTemplateProvider = kafkaTemplateProvider;
        this.consumer = consumer;
    }

    @Override
    public String incidentId() {
        return "INC-ECOM-020";
    }

    @Override
    public LoadResult runLoad(LoadRunner loadRunner) {
        KafkaTemplate<String, OrderEventMessage> live = kafkaTemplateProvider.getIfAvailable();
        if (live != null) {
            Optional<LoadResult> measured = runAgainstBroker(loadRunner, live);
            if (measured.isPresent()) {
                return measured.get();
            }
        }
        return runInProcess(loadRunner);
    }

    private Optional<LoadResult> runAgainstBroker(LoadRunner loadRunner, KafkaTemplate<String, OrderEventMessage> live) {
        Map<String, Object> producerConfig = new HashMap<>(live.getProducerFactory().getConfigurationProperties());
        producerConfig.put(ProducerConfig.MAX_BLOCK_MS_CONFIG, 3000);
        producerConfig.put(ProducerConfig.REQUEST_TIMEOUT_MS_CONFIG, 3000);
        producerConfig.put(ProducerConfig.DELIVERY_TIMEOUT_MS_CONFIG, 6000);
        Map<String, Object> adminConfig = new HashMap<>();
        adminConfig.put(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, producerConfig.get(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG));
        adminConfig.put(AdminClientConfig.REQUEST_TIMEOUT_MS_CONFIG, 3000);
        adminConfig.put(AdminClientConfig.DEFAULT_API_TIMEOUT_MS_CONFIG, 5000);
        DefaultKafkaProducerFactory<String, OrderEventMessage> factory = null;
        try (AdminClient admin = AdminClient.create(adminConfig)) {
            List<TopicPartition> partitions = partitionsOf(admin);
            awaitBacklogDrain(admin, partitions);
            Map<TopicPartition, Long> starts = endOffsets(admin, partitions);
            long backlogBefore = backlog(admin, partitions, starts);
            factory = new DefaultKafkaProducerFactory<>(producerConfig);
            KafkaTemplate<String, OrderEventMessage> template = new KafkaTemplate<>(factory);
            LoadResult load = loadRunner.run(BROKER_EVENTS, BROKER_EVENTS, Duration.ofSeconds(10), index -> {
                try {
                    template.send(TOPIC, "WS-012-" + index, new OrderEventMessage(
                            "WS-ORD-012-" + index, "WS-CUST-012", "CONFIRMED", 100.00, System.currentTimeMillis()))
                            .get(5, TimeUnit.SECONDS);
                    return 200;
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return 500;
                } catch (ExecutionException | TimeoutException e) {
                    return 500;
                }
            });
            if (count(load.statusCodes(), 200) == 0) {
                return Optional.empty();
            }
            Map<TopicPartition, Long> ends = endOffsets(admin, partitions);
            long lagAfterPublish = remaining(admin, partitions, starts, ends);
            long startedAt = System.currentTimeMillis();
            long lagNow = lagAfterPublish;
            while (lagNow > 0 && System.currentTimeMillis() - startedAt < DRAIN_WINDOW_MILLIS) {
                sleep(POLL_MILLIS);
                lagNow = remaining(admin, partitions, starts, ends);
            }
            long waited = System.currentTimeMillis() - startedAt;
            long consumed = Math.max(0, lagAfterPublish - lagNow);
            remember(Map.of(
                    "brokerBacked", 1,
                    "eventsPublished", count(load.statusCodes(), 200),
                    "backlogBeforePublish", backlogBefore,
                    "lagAfterPublish", lagAfterPublish,
                    "lagAfterWindow", lagNow,
                    "drainWaitMs", waited,
                    "recordsConsumedInWindow", consumed));
            return Optional.of(load);
        } catch (RuntimeException | ExecutionException | TimeoutException e) {
            log.warn("Workshop 012 could not measure the consumer group on the broker: {}", e.getMessage());
            return Optional.empty();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        } finally {
            if (factory != null) {
                factory.destroy();
            }
        }
    }

    private LoadResult runInProcess(LoadRunner loadRunner) {
        LoadResult load = loadRunner.run(LOCAL_EVENTS, 1, Duration.ofSeconds(15), index -> {
            OrderEventMessage event = new OrderEventMessage(
                    "WS-ORD-012-" + index, "WS-CUST-012", "CONFIRMED", 100.00, System.currentTimeMillis());
            consumer.handleOrderEvent(new ConsumerRecord<>(TOPIC, 0, index, "WS-012-" + index, event));
            return 200;
        });
        remember(Map.of(
                "brokerBacked", 0,
                "eventsPublished", load.completed(),
                "backlogBeforePublish", 0L,
                "lagAfterPublish", 0L,
                "lagAfterWindow", 0L,
                "drainWaitMs", load.elapsedMillis(),
                "recordsConsumedInWindow", (long) load.completed()));
        return load;
    }

    private static List<TopicPartition> partitionsOf(AdminClient admin)
            throws ExecutionException, InterruptedException, TimeoutException {
        return admin.describeTopics(List.of(TOPIC)).allTopicNames()
                .get(ADMIN_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .get(TOPIC).partitions().stream()
                .map(info -> new TopicPartition(TOPIC, info.partition()))
                .toList();
    }

    private static Map<TopicPartition, Long> endOffsets(AdminClient admin, List<TopicPartition> partitions)
            throws ExecutionException, InterruptedException, TimeoutException {
        Map<TopicPartition, OffsetSpec> spec = new HashMap<>();
        partitions.forEach(partition -> spec.put(partition, OffsetSpec.latest()));
        var latest = admin.listOffsets(spec).all().get(ADMIN_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        Map<TopicPartition, Long> result = new HashMap<>();
        partitions.forEach(partition -> result.put(partition, latest.get(partition).offset()));
        return result;
    }

    private static Map<TopicPartition, Long> consumedOffsets(AdminClient admin, List<TopicPartition> partitions)
            throws ExecutionException, InterruptedException, TimeoutException {
        Map<TopicPartition, OffsetSpec> spec = new HashMap<>();
        partitions.forEach(partition -> spec.put(partition, OffsetSpec.earliest()));
        var earliest = admin.listOffsets(spec).all().get(ADMIN_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        Map<TopicPartition, OffsetAndMetadata> committed = admin.listConsumerGroupOffsets(GROUP)
                .partitionsToOffsetAndMetadata().get(ADMIN_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        Map<TopicPartition, Long> result = new HashMap<>();
        for (TopicPartition partition : partitions) {
            OffsetAndMetadata position = committed.get(partition);
            result.put(partition, position != null ? position.offset() : earliest.get(partition).offset());
        }
        return result;
    }

    private static long backlog(AdminClient admin, List<TopicPartition> partitions, Map<TopicPartition, Long> ends)
            throws ExecutionException, InterruptedException, TimeoutException {
        Map<TopicPartition, Long> consumed = consumedOffsets(admin, partitions);
        long total = 0;
        for (TopicPartition partition : partitions) {
            total += Math.max(0, ends.get(partition) - consumed.get(partition));
        }
        return total;
    }

    private static long remaining(AdminClient admin, List<TopicPartition> partitions,
                                  Map<TopicPartition, Long> starts, Map<TopicPartition, Long> ends)
            throws ExecutionException, InterruptedException, TimeoutException {
        Map<TopicPartition, Long> consumed = consumedOffsets(admin, partitions);
        long total = 0;
        for (TopicPartition partition : partitions) {
            long from = Math.max(consumed.get(partition), starts.get(partition));
            total += Math.max(0, ends.get(partition) - from);
        }
        return total;
    }

    private static void awaitBacklogDrain(AdminClient admin, List<TopicPartition> partitions)
            throws ExecutionException, InterruptedException, TimeoutException {
        long startedAt = System.currentTimeMillis();
        while (System.currentTimeMillis() - startedAt < BACKLOG_WAIT_MILLIS
                && backlog(admin, partitions, endOffsets(admin, partitions)) > 0) {
            sleep(POLL_MILLIS);
        }
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public Map<String, Object> collectEvidence(LoadResult load) {
        Map<String, Object> measured = recall();
        int events = intOf(measured, "eventsPublished");
        Map<String, Object> evidence = baseEvidence(load);
        evidence.put("brokerBacked", intOf(measured, "brokerBacked"));
        evidence.put("eventsPublished", events);
        evidence.put("backlogBeforePublish", longOf(measured, "backlogBeforePublish"));
        evidence.put("lagAfterPublish", longOf(measured, "lagAfterPublish"));
        evidence.put("lagAfterWindow", longOf(measured, "lagAfterWindow"));
        evidence.put("drainWaitMs", longOf(measured, "drainWaitMs"));
        evidence.put("recordsConsumedInWindow", longOf(measured, "recordsConsumedInWindow"));
        evidence.put("millisPerEvent", intOf(measured, "brokerBacked") == 0 && events > 0
                ? load.elapsedMillis() / events : 0L);
        return evidence;
    }

    @Override
    public WorkshopVerdict decideVerdict(LoadResult load, Map<String, Object> evidence) {
        boolean slow = intOf(evidence, "brokerBacked") == 1
                ? longOf(evidence, "lagAfterWindow") > 0
                : longOf(evidence, "millisPerEvent") > SLOW_MILLIS_PER_EVENT;
        return slow ? WorkshopVerdict.INCIDENT_REPRODUCED : WorkshopVerdict.RESOLVED;
    }
}
