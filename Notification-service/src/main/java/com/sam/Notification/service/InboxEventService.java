package com.sam.Notification.service;


import com.sam.Notification.domin.InboxEvent;
import com.sam.Notification.domin.NotificationEvent;
import com.sam.Notification.repository.InboxEventRepository;
import com.sam.Notification.utility.InboxStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Service
@RequiredArgsConstructor
public class InboxEventService {

    private final InboxEventRepository inboxEventRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    public boolean saveIncomingEvent(NotificationEvent event) {

        if (event.getEventId() == null || event.getEventId().isBlank()) {
            throw new IllegalArgumentException("Event ID is required");
        }

        if (event.getEventType() == null || event.getEventType().isBlank()) {
            throw new IllegalArgumentException("Event type is required");
        }

        if (inboxEventRepository.existsByEventId(event.getEventId())) {
            return false;
        }

        try {
            String payload = objectMapper.writeValueAsString(event);

            InboxEvent inboxEvent = InboxEvent.builder()
                    .eventId(event.getEventId())
                    .eventType(event.getEventType())
                    .sourceService(event.getSource())
                    .correlationId(event.getCorrelationId())
                    .payload(payload)
                    .status(InboxStatus.RECEIVED)
                    .build();

            inboxEventRepository.saveAndFlush(inboxEvent);

            return true;

        } catch (Exception exception) {
            throw new IllegalArgumentException("Unable to serialize notification event", exception);
        }
    }
}
