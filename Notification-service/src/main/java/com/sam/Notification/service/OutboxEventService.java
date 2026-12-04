package com.sam.Notification.service;


import com.sam.Notification.domin.OutboxEvent;
import com.sam.Notification.repository.OutboxEventRepository;
import com.sam.Notification.utility.OutboxStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Service
@RequiredArgsConstructor
public class OutboxEventService {

    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;

    /**
     * Saves an event in the outbox.
     *
     * This method joins the caller's transaction when one exists.
     * The event is committed together with the business operation.
     */
    @Transactional
    public OutboxEvent saveEvent(
            String eventKey,
            String aggregateId,
            String eventType,
            String topic,
            Object eventPayload
    ) {
        if (eventKey == null || eventKey.isBlank()) {
            throw new IllegalArgumentException("Event key is required");
        }

        if (eventType == null || eventType.isBlank()) {
            throw new IllegalArgumentException("Event type is required");
        }

        if (topic == null || topic.isBlank()) {
            throw new IllegalArgumentException("Kafka topic is required");
        }

        if (outboxEventRepository.existsByEventKey(eventKey)) {
            return outboxEventRepository.findAll()
                    .stream()
                    .filter(event -> eventKey.equals(event.getEventKey()))
                    .findFirst()
                    .orElseThrow(() ->
                            new IllegalStateException(
                                    "Outbox event exists but could not be loaded"
                            )
                    );
        }

        String payload = serialize(eventPayload);

        OutboxEvent outboxEvent = OutboxEvent.builder()
                .eventKey(eventKey)
                .aggregateId(aggregateId)
                .eventType(eventType)
                .topic(topic)
                .payload(payload)
                .status(OutboxStatus.PENDING)
                .attemptCount(0)
                .build();

        return outboxEventRepository.save(outboxEvent);
    }

    private String serialize(Object eventPayload) {
        return objectMapper.writeValueAsString(eventPayload);
    }
}
