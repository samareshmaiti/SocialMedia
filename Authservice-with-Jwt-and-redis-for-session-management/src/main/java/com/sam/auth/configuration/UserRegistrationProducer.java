package com.sam.auth.configuration;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sam.auth.domain.kafka.UserRegistrationEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;

@Component
@RequiredArgsConstructor
@Slf4j
public class UserRegistrationProducer {

    private static final String TOPIC = "user.registered.v1";

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public CompletableFuture<SendResult<String, String>> publish(
            UserRegistrationEvent event) {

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
                            .getBytes(StandardCharsets.UTF_8)
            );

            return kafkaTemplate.send(record)
                    .whenComplete((result, exception) -> {
                        if (exception != null) {
                            log.error(
                                    "Failed to publish registration event. eventId={}, userId={}",
                                    event.getEventId(),
                                    event.getUserId(),
                                    exception
                            );
                        } else {
                            log.info(
                                    "Registration event published. eventId={}, userId={}, partition={}, offset={}",
                                    event.getEventId(),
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
