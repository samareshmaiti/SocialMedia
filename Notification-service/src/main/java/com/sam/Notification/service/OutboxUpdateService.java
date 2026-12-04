package com.sam.Notification.service;


import com.sam.Notification.domin.OutboxEvent;
import com.sam.Notification.repository.OutboxEventRepository;
import com.sam.Notification.utility.OutboxStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class OutboxUpdateService {

    private static final int MAX_ATTEMPTS = 10;

    private final OutboxEventRepository outboxEventRepository;

    @Transactional
    public void markPublished(UUID eventId) {

        OutboxEvent event = findEvent(eventId);

        event.setStatus(OutboxStatus.PUBLISHED);
        event.setPublishedAt(Instant.now());
        event.setNextRetryAt(null);
        event.setLockedUntil(null);
    }

    @Transactional
    public void markFailed(UUID eventId, Exception exception) {

        OutboxEvent event = findEvent(eventId);

        int attempts = event.getAttemptCount() + 1;
        event.setAttemptCount(attempts);
        event.setLockedUntil(null);

        if (attempts >= MAX_ATTEMPTS) {
            event.setStatus(OutboxStatus.FAILED);
            event.setNextRetryAt(null);
        } else {
            event.setStatus(OutboxStatus.PENDING);

            long delaySeconds = Math.min(
                    3600L,
                    5L * (1L << Math.min(attempts - 1, 9))
            );

            event.setNextRetryAt(
                    Instant.now().plusSeconds(delaySeconds)
            );
        }

        log.error(
                "Outbox publishing failed. eventId={}, attempt={}",
                eventId,
                attempts,
                exception
        );
    }

    private OutboxEvent findEvent(UUID eventId) {
        return outboxEventRepository.findById(eventId)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Outbox event not found: " + eventId
                        )
                );
    }
}
