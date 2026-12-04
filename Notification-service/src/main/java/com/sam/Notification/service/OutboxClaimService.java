package com.sam.Notification.service;


import com.sam.Notification.domin.OutboxEvent;
import com.sam.Notification.repository.OutboxEventRepository;
import com.sam.Notification.utility.OutboxStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OutboxClaimService {

    private final OutboxEventRepository outboxEventRepository;

    @Value("${app.outbox.batch-size:50}")
    private int batchSize;

    @Value("${app.outbox.lease-seconds:120}")
    private long leaseSeconds;

    @Transactional
    public List<UUID> claimReadyEvents() {

        List<OutboxEvent> events =
                outboxEventRepository.claimReadyEvents(batchSize);

        Instant now = Instant.now();
        Instant leaseExpiry = now.plusSeconds(leaseSeconds);

        for (OutboxEvent event : events) {
            event.setStatus(
                    OutboxStatus.PROCESSING
            );
            event.setLockedUntil(leaseExpiry);
        }

        return events.stream()
                .map(OutboxEvent::getId)
                .toList();
    }
}
