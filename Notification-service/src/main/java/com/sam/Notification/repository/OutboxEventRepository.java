package com.sam.Notification.repository;


import com.sam.Notification.domin.OutboxEvent;
import com.sam.Notification.utility.OutboxStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {

    List<OutboxEvent> findTop100ByStatusOrderByCreatedAtAsc(OutboxStatus status);
    boolean existsByEventKey(String eventKey);
    Optional<OutboxEvent> findByEventKey(String eventKey);
    @Query("SELECT e FROM OutboxEvent e WHERE e.status = :status AND (e.nextRetryAt IS NULL OR e.nextRetryAt <= CURRENT_TIMESTAMP) ORDER BY e.createdAt ASC")
    List<OutboxEvent> findReadyToPublish(@Param("status") OutboxStatus status);

    @Query(value = """
        SELECT * FROM outbox_events
        WHERE (
            (
                status = 'PENDING'
                AND ( next_retry_at IS NULL OR next_retry_at <= CURRENT_TIMESTAMP
                )
            )
            OR
            (
                status = 'PROCESSING' AND locked_until <= CURRENT_TIMESTAMP
            )
        )
        ORDER BY created_at ASC
        LIMIT :batchSize
        FOR UPDATE SKIP LOCKED
        """, nativeQuery = true)
    List<OutboxEvent> claimReadyEvents(@Param("batchSize") int batchSize);

}
