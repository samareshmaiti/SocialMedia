package com.sam.profile.service.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sam.profile.domain.kafka.ProfileACKEvent;
import org.springframework.stereotype.Service;

/** Queues a profile ACK in the outbox; OutboxPublisher sends it to "user.profile-ack.v1". */
@Service
public class ProfileACKOutbox {

    private static final String TOPIC = "user.profile-ack.v1";

    private final ObjectMapper mapper;
    private final OutboxService outbox;

    public ProfileACKOutbox(ObjectMapper mapper, OutboxService outbox) {
        this.mapper = mapper;
        this.outbox = outbox;
    }

    public void enqueue(ProfileACKEvent event) {
        try {
            outbox.enqueue(event.getEventId(), TOPIC, event.getUserId().toString(), mapper.writeValueAsString(event));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not serialize profile ACK event", e);
        }
    }
}
