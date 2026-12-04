
package com.sam.Notification.repository;

import com.sam.Notification.domin.NotificationDelivery;
import com.sam.Notification.utility.DeliveryStatus;
import com.sam.Notification.utility.NotificationChannel;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface NotificationDeliveryRepository
        extends JpaRepository<NotificationDelivery, UUID> {

    // Existing method: retained for compatibility.
    @Query("""
        SELECT d
        FROM NotificationDelivery d
        WHERE d.status IN :statuses
          AND (
              d.nextRetryAt IS NULL
              OR d.nextRetryAt <= :now
          )
        """)
    List<NotificationDelivery> findReadyDeliveries(
            @Param("statuses") List<DeliveryStatus> statuses,
            @Param("now") Instant now
    );

    Optional<NotificationDelivery> findByNotificationIdAndChannel(
            UUID notificationId,
            NotificationChannel channel
    );

    /*
     * Atomically claims deliveries.
     *
     * Eligible records:
     * 1. PENDING
     * 2. RETRYING and due for retry
     * 3. PROCESSING with an expired lease
     *
     * PostgreSQL-specific query.
     */


    @Query(value = """
    WITH candidates AS (
        SELECT id
        FROM notification_delivery
        WHERE
            (
                status IN ('PENDING', 'RETRYING')
                AND (
                    next_retry_at IS NULL
                    OR next_retry_at <= :now
                )
            )
            OR
            (
                status = 'PROCESSING'
                AND locked_until IS NOT NULL
                AND locked_until <= :now
            )
        ORDER BY created_at
        FOR UPDATE SKIP LOCKED
        LIMIT :batchSize
    )
    UPDATE notification_delivery d
    SET
        status = 'PROCESSING',
        processing_started_at = :now,
        locked_until = :lockedUntil,
        lock_token = gen_random_uuid(),
        attempt_count = COALESCE(d.attempt_count, 0) + 1,
        last_attempt_at = :now,
        updated_at = :now
    FROM candidates c
    WHERE d.id = c.id
    RETURNING d.*
    """, nativeQuery = true)
    List<NotificationDelivery> claimReadyDeliveries(
            @Param("now") Instant now,
            @Param("lockedUntil") Instant lockedUntil,
            @Param("batchSize") int batchSize
    );
    @Modifying
    @Query(value = """
        UPDATE notification_delivery
        SET status = 'SENT',
            sent_at = :now,
            next_retry_at = NULL,
            failure_reason = NULL,
            lock_token = NULL,
            locked_until = NULL,
            processing_started_at = NULL,
            updated_at = :now
        WHERE id = :id
          AND status = 'PROCESSING'
          AND lock_token = :lockToken
          AND locked_until > :now
        """, nativeQuery = true)
    int completeDelivery(
            @Param("id") UUID id,
            @Param("lockToken") UUID lockToken,
            @Param("now") Instant now
    );
    @Modifying
    @Query(value = """
    UPDATE notification_delivery
    SET status = :status,
        failure_reason = :reason,
        next_retry_at = :nextRetryAt,
        locked_until = NULL,
        processing_started_at = NULL,
        lock_token = NULL,
        updated_at = :now
    WHERE id = :id
      AND status = 'PROCESSING'
      AND lock_token = :lockToken
      AND locked_until > :now
    """, nativeQuery = true)
    int failDelivery(
            @Param("id") UUID id,
            @Param("lockToken") UUID lockToken,
            @Param("status") String status,
            @Param("reason") String reason,
            @Param("nextRetryAt") Instant nextRetryAt,
            @Param("now") Instant now
    );
    @Query("""
    SELECT d
    FROM NotificationDelivery d
    JOIN FETCH d.notification
    WHERE d.id = :deliveryId
    """)
    Optional<NotificationDelivery> findByIdWithNotification(
            @Param("deliveryId") UUID deliveryId
    );
}
