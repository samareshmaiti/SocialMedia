package com.sam.auth.domain.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WelcomeEmailEvent {
    private UUID eventId;
    private UUID userId; // Match savedUser.getId() type
    private String email;
    private String fullName;
    private Instant occurredAt;
    private int schemaVersion;
    private String eventType;
}
