package com.sam.profile.domain.kafka;

import com.sam.profile.utility.DeliveryStatus;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@ToString
@Builder
public class ProfileACKEvent {
    private UUID eventId;
    private UUID correlationId;
    private UUID userId;

    private DeliveryStatus status;
    private String failureCode;

    private Instant occurredAt;
    private int schemaVersion;
}
