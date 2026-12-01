package com.sam.profile.service.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sam.profile.domain.kafka.ProfileACKEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

@Component
@RequiredArgsConstructor
@Slf4j
public class ProfileACKProducer {

    private static final String TOPIC = "user.profile-ack.v1";

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public CompletableFuture<SendResult<String, String>> publish(
            ProfileACKEvent event) {

        try {
            String payload = objectMapper.writeValueAsString(event);

            ProducerRecord<String, String> record =
                    new ProducerRecord<>(
                            TOPIC,
                            event.getUserId().toString(),
                            payload
                    );

            record.headers().add(
                    "event-id",
                    event.getEventId().toString()
                            .getBytes(java.nio.charset.StandardCharsets.UTF_8)
            );

            return kafkaTemplate.send(record)
                    .whenComplete((result, exception) -> {
                        if (exception != null) {
                            log.error(
                                    "Failed to publish profile ACK. eventId={}, correlationId={}, userId={}",
                                    event.getEventId(),
                                    event.getCorrelationId(),
                                    event.getUserId(),
                                    exception
                            );
                        } else {
                            log.info(
                                    "Profile ACK published. eventId={}, correlationId={}, userId={}, partition={}, offset={}",
                                    event.getEventId(),
                                    event.getCorrelationId(),
                                    event.getUserId(),
                                    result.getRecordMetadata().partition(),
                                    result.getRecordMetadata().offset()
                            );
                        }
                    });

        } catch (JsonProcessingException exception) {
            return CompletableFuture.failedFuture(exception);
        }
    }
}
