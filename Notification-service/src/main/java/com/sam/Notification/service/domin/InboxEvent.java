package com.sam.Notification.service.domin;

import com.sam.Notification.service.utility.InboxStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
    name = "inbox_events",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_inbox_event_id",
            columnNames = "event_id"
        )
    },
    indexes = {
        @Index(
            name = "idx_inbox_status_received",
            columnList = "status, received_at"
        )
    }
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InboxEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "event_id", nullable = false, length = 150)
    private String eventId;

    @Column(name = "event_type", nullable = false, length = 100)
    private String eventType;

    @Column(name = "source_service", nullable = false, length = 100)
    private String sourceService;

    @Column(name = "correlation_id", length = 150)
    private String correlationId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InboxStatus status;

    @Column(name = "received_at", nullable = false, updatable = false)
    private Instant receivedAt;

    @Column(name = "processed_at")
    private Instant processedAt;

    @Column(name = "failure_reason", columnDefinition = "TEXT")
    private String failureReason;

    @PrePersist
    protected void onCreate() {
        receivedAt = Instant.now();

        if (status == null) {
            status = InboxStatus.RECEIVED;
        }
    }
}
