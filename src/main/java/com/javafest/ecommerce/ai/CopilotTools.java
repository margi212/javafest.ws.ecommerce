package com.javafest.ecommerce.ai;

import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.ListOffsetsResult.ListOffsetsResultInfo;
import org.apache.kafka.clients.admin.OffsetSpec;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.common.TopicPartition;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@Slf4j
public class CopilotTools {

    private final ObjectProvider<KafkaAdmin> kafkaAdmin;

    public CopilotTools(ObjectProvider<KafkaAdmin> kafkaAdmin) {
        this.kafkaAdmin = kafkaAdmin;
    }

    @Tool(description = "Read the total consumer lag of a Kafka consumer group on a topic")
    public String getConsumerLag(@ToolParam(description = "Consumer group id") String group,
                                 @ToolParam(description = "Topic name") String topic) throws Exception {
        KafkaAdmin admin = kafkaAdmin.getIfAvailable();
        if (admin == null) {
            return "Kafka is not available";
        }
        try (Admin client = Admin.create(admin.getConfigurationProperties())) {
            Map<TopicPartition, OffsetAndMetadata> committed = client.listConsumerGroupOffsets(group)
                .partitionsToOffsetAndMetadata().get();
            Map<TopicPartition, OffsetSpec> request = new HashMap<>();
            committed.keySet().stream().filter(tp -> tp.topic().equals(topic))
                .forEach(tp -> request.put(tp, OffsetSpec.latest()));
            Map<TopicPartition, ListOffsetsResultInfo> latest = client.listOffsets(request).all().get();
            long lag = latest.entrySet().stream()
                .mapToLong(e -> e.getValue().offset() - committed.get(e.getKey()).offset())
                .sum();
            return "Group " + group + " lag on " + topic + " is " + lag;
        }
    }

    @Tool(description = "Reset the committed offsets of a Kafka consumer group on a topic to the earliest offset")
    public String resetConsumerGroupOffsets(@ToolParam(description = "Consumer group id") String group,
                                            @ToolParam(description = "Topic name") String topic) throws Exception {
        KafkaAdmin admin = kafkaAdmin.getIfAvailable();
        if (admin == null) {
            return "Kafka is not available";
        }
        try (Admin client = Admin.create(admin.getConfigurationProperties())) {
            List<TopicPartition> partitions = client.describeTopics(List.of(topic)).allTopicNames().get()
                .get(topic).partitions().stream()
                .map(p -> new TopicPartition(topic, p.partition()))
                .toList();
            Map<TopicPartition, OffsetSpec> request = new HashMap<>();
            partitions.forEach(tp -> request.put(tp, OffsetSpec.earliest()));
            Map<TopicPartition, ListOffsetsResultInfo> earliest = client.listOffsets(request).all().get();
            Map<TopicPartition, OffsetAndMetadata> target = new HashMap<>();
            earliest.forEach((tp, info) -> target.put(tp, new OffsetAndMetadata(info.offset())));
            client.alterConsumerGroupOffsets(group, target).all().get();
        }
        log.warn("Copilot reset offsets of group {} on topic {} to earliest", group, topic);
        return "Offsets of group " + group + " on topic " + topic + " reset to earliest";
    }
}
