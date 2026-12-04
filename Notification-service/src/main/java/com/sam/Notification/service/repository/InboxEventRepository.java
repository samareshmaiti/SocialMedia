package com.sam.Notification.service.repository;

import com.example.notification.entity.InboxEvent;
import com.example.notification.enums.InboxStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface InboxEventRepository
        extends JpaRepository<InboxEvent, UUID> {

    Optional<InboxEvent> findByEventId(String eventId);

    boolean existsByEventId(String eventId);

    Optional<InboxEvent> findByEventIdAndStatus(
            String eventId,
            InboxStatus status
    );
}
