package com.sam.Notification.repository;


import com.sam.Notification.domin.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository
        extends JpaRepository<Notification, UUID> {

    Page<Notification> findByUserIdOrderByCreatedAtDesc(
            String userId,
            Pageable pageable
    );

    long countByUserIdAndReadAtIsNull(String userId);
    Optional<Notification> findBySourceEventId(String sourceEventId);
    Optional<Notification> findByIdAndUserId(
            UUID id,
            String userId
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
