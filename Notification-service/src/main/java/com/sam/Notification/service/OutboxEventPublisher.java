package com.sam.Notification.service;


import com.sam.Notification.domin.OutboxEvent;
import com.sam.Notification.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class OutboxEventPublisher {

    private final OutboxClaimService outboxClaimService;
    private final OutboxUpdateService outboxUpdateService;
    private final OutboxEventRepository outboxEventRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Scheduled(fixedDelayString = "${app.outbox.poll-interval-ms:5000}")
    public void publishPendingEvents() {

        List<UUID> eventIds = outboxClaimService.claimReadyEvents();

        for (UUID eventId : eventIds) {
            publishEvent(eventId);
        }
    }

    private void publishEvent(UUID eventId) {

        OutboxEvent event = outboxEventRepository.findById(eventId)
                .orElse(null);

        if (event == null) {
            return;
        }

        try {
            SendResult<String, String> result = kafkaTemplate
                    .send(
                            event.getTopic(),
                            event.getAggregateId(),
                            event.getPayload()
                    )
                    .get(10, TimeUnit.SECONDS);

            outboxUpdateService.markPublished(eventId);

            log.info(
                    "Outbox event published. eventId={}, topic={}, partition={}, offset={}",
                    eventId,
                    event.getTopic(),
                    result.getRecordMetadata().partition(),
                    result.getRecordMetadata().offset()
            );

        } catch (Exception exception) {
            outboxUpdateService.markFailed(eventId, exception);
        }
    }
}
