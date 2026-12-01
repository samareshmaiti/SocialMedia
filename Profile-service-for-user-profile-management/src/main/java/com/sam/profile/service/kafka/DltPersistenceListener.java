package com.sam.profile.service.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sam.profile.domain.kafka.DeadLetterEventEntity;
import com.sam.profile.repository.kafka.DeadLetterEventRepository;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

/** Stores every record that landed on the DLT so it can be inspected / replayed later. */
@Component
public class DltPersistenceListener {

    private final DeadLetterEventRepository repository;
    private final ObjectMapper mapper;

    @Value("${app.kafka.consumer-name:profile-service}")
    private String consumerName;

    public DltPersistenceListener(DeadLetterEventRepository r, ObjectMapper m) {
        repository = r;
        mapper = m;
    }

    @KafkaListener(
            topics = "${app.kafka.dlt-topic}",
            groupId = "${app.kafka.dlt-group:${app.kafka.consumer-name:profile-service}-dlt}",
            containerFactory = "dltListenerContainerFactory")
    public void persist(ConsumerRecord<String, String> record) throws Exception {
        Map<String, String> headers = new LinkedHashMap<>();
        record.headers().forEach(h -> headers.put(h.key(), Base64.getEncoder().encodeToString(h.value())));

        String sourceTopic = text(record, "kafka_dlt-original-topic", record.topic());
        Integer sourcePartition = intHeader(record, "kafka_dlt-original-partition", record.partition());
        Long sourceOffset = longHeader(record, "kafka_dlt-original-offset", record.offset());
        String error = text(record, "kafka_dlt-exception-message", "unknown");

        repository.save(new DeadLetterEventEntity(
                consumerName, sourceTopic, sourcePartition, sourceOffset,
                record.key(), record.value(), mapper.writeValueAsString(headers), error));
    }

    private static String text(ConsumerRecord<?, ?> r, String name, String fallback) {
        Header h = r.headers().lastHeader(name);
        return h == null ? fallback : new String(h.value(), StandardCharsets.UTF_8);
    }

    private static Integer intHeader(ConsumerRecord<?, ?> r, String name, Integer fallback) {
        Header h = r.headers().lastHeader(name);
        return (h == null || h.value().length != 4) ? fallback : ByteBuffer.wrap(h.value()).getInt();
    }

    private static Long longHeader(ConsumerRecord<?, ?> r, String name, Long fallback) {
        Header h = r.headers().lastHeader(name);
        return (h == null || h.value().length != 8) ? fallback : ByteBuffer.wrap(h.value()).getLong();
    }
}
