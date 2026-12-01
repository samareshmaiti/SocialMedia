package com.sam.auth.domain.kafka;

import lombok.*;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@ToString
public class UserRegistrationEvent {
    private UUID eventId;
    private UUID userId;
    private String fullName;
    private String username;
    private String email;
    private String phoneNo;
    private String address;
    private Instant occurredAt;
    private int schemaVersion;

}
