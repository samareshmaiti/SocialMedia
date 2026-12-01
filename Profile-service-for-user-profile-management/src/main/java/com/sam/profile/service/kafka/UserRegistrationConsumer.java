package com.sam.profile.service.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sam.profile.domain.kafka.UserRegistrationEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Slf4j
@Transactional
public class UserRegistrationConsumer {

    private final ObjectMapper objectMapper;
   private final RegistrationEventHandler registrationEventHandler;

    @KafkaListener(topics = "user.registered.v1")
    public void consume(ConsumerRecord<String, String> record)
            throws Exception {

        UserRegistrationEvent event = objectMapper.readValue(record.value(), UserRegistrationEvent.class);

        log.info("Registration event received. eventId={}, userId={}, partition={}, offset={}", event.getEventId(), event.getUserId(), record.partition(), record.offset());

        // Must be idempotent. A repeated event must not create
        // a duplicate profile.
        registrationEventHandler.handle(event);

        log.info("Registration event processed. eventId={}, userId={}", event.getEventId(), event.getUserId());
    }
}
