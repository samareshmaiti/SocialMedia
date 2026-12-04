package com.sam.Notification.repository;


import com.sam.Notification.domin.InboxEvent;
import com.sam.Notification.utility.InboxStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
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
    @Modifying
    @Query("""
    UPDATE Notification n
    SET n.readAt = :now,
        n.updatedAt = :now
    WHERE n.userId = :userId
      AND n.readAt IS NULL
    """)
    int markAllAsRead(
            @Param("userId") String userId,
            @Param("now") Instant now
    );
}
