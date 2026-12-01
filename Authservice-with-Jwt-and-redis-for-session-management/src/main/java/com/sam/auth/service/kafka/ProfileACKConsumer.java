
package com.sam.auth.service.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sam.auth.domain.kafka.ProfileACKEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class ProfileACKConsumer {

    private static final String CONSUMER_NAME = "auth-profile-ack";

    private final ObjectMapper objectMapper;
    private final InboxService inboxService;
    private final ProfileACKHandler profileACKHandler;

    @KafkaListener(
            topics = "user.profile-ack.v1",
            groupId = "auth-service-profile-acks"
    )
    public void consume(ConsumerRecord<String, String> record)
            throws Exception {

        ProfileACKEvent event = objectMapper.readValue(
                record.value(),
                ProfileACKEvent.class
        );

        if (event.getEventId() == null) {
            throw new IllegalArgumentException(
                    "Profile ACK eventId cannot be null"
            );
        }

        log.info(
                "Profile ACK received. eventId={}, correlationId={}, userId={}, status={}",
                event.getEventId(),
                event.getCorrelationId(),
                event.getUserId(),
                event.getStatus()
        );

        profileACKHandler.handleWithInbox(
                CONSUMER_NAME,
                event
        );

        log.info(
                "Profile ACK processing completed. eventId={}, userId={}",
                event.getEventId(),
                event.getUserId()
        );
    }
}
