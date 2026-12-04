package com.sam.Notification.config;


import com.sam.Notification.domin.NotificationEvent;
import com.sam.Notification.service.InboxEventService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationEventConsumer {

    private final InboxEventService inboxEventService;

    @KafkaListener(
        topics = {
            "${app.kafka.topics.user-events}",
            "${app.kafka.topics.profile-events}",
            "${app.kafka.topics.order-events}",
            "${app.kafka.topics.payment-events}"
        },
        groupId = "${spring.kafka.consumer.group-id}"
    )
    public void consume(NotificationEvent event, Acknowledgment acknowledgment) {

        try {
            boolean saved = inboxEventService.saveIncomingEvent(event);

            if (saved) {
                log.info("Notification event persisted. eventId={}, eventType={}", event.getEventId(), event.getEventType());
            } else {
                log.info(
                        "Duplicate notification event ignored. eventId={}",
                        event.getEventId()
                );
            }

            // Called only after the transactional service has returned.
            acknowledgment.acknowledge();

        } catch (DataIntegrityViolationException exception) {

            // A concurrent consumer may have inserted the same event.
            log.info("Duplicate event detected by database constraint. eventId={}", event.getEventId());
            acknowledgment.acknowledge();

        } catch (Exception exception) {
            log.error("Failed to persist Kafka event. eventId={}", event.getEventId(), exception);

            // Do not acknowledge. Kafka error handling will retry or route
            // the event to the dead-letter topic.
            throw exception;
        }
    }
}
