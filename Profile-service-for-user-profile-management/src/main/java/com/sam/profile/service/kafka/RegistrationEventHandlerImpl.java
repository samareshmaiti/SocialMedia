package com.sam.profile.service.kafka;

import com.sam.profile.domain.dto.ProfileDetails;
import com.sam.profile.domain.kafka.ProfileACKEvent;
import com.sam.profile.domain.kafka.UserRegistrationEvent;
import com.sam.profile.repository.UserProfileRepository;
import com.sam.profile.utility.DeliveryStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class RegistrationEventHandlerImpl implements RegistrationEventHandler {

    private static final String CONSUMER_NAME = "profile-registration";

    private final InboxService inboxService;
    private final UserProfileRepository profileRepository;
    private final ProfileACKOutbox ackOutbox;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void handle(UserRegistrationEvent event) {
        if (event == null || event.getEventId() == null || event.getUserId() == null) {
            throw new IllegalArgumentException("Registration event is missing eventId or userId");
        }

        // 1. Idempotency: a redelivered event is skipped, never processed twice
        if (!inboxService.markIfNew(CONSUMER_NAME, event.getEventId())) {
            log.info("Duplicate registration event ignored. eventId={}", event.getEventId());
            return;
        }

        // 2. user_profiles requires full_name, username and email (NOT NULL).
        //    Reject cleanly instead of throwing, so the event doesn't loop into the DLT.
        String failureCode = validate(event);
        if (failureCode != null) {
            log.warn("Registration event rejected. eventId={}, reason={}", event.getEventId(), failureCode);
            sendAck(event, DeliveryStatus.REJECTED, failureCode);
            return;
        }

        // 3. Create the profile (unique per user)
        if (!profileRepository.existsByUserId(event.getUserId())) {
            ProfileDetails profile = new ProfileDetails();
            profile.setUserId(event.getUserId());
            profile.setFullName(event.getFullName().trim());
            profile.setUsername(event.getUsername().trim());
            profile.setEmail(event.getEmail().trim());
            profile.setPhoneNo(event.getPhoneNo());
            profile.setAddress(event.getAddress());
            profileRepository.save(profile);
            log.info("Profile created. userId={}, username={}", event.getUserId(), event.getUsername());
        }

        // 4. Tell the Auth service (it flips profile_status PENDING -> CREATED)
        sendAck(event, DeliveryStatus.SUCCESS, null);
    }

    private String validate(UserRegistrationEvent e) {
        if (isBlank(e.getFullName())) return "FULL_NAME_REQUIRED";
        if (isBlank(e.getUsername())) return "USERNAME_REQUIRED";
        if (isBlank(e.getEmail()))    return "EMAIL_REQUIRED";
        return null;
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private void sendAck(UserRegistrationEvent event, DeliveryStatus status, String failureCode) {
        ackOutbox.enqueue(ProfileACKEvent.builder()
                .eventId(UUID.randomUUID())          // the ACK's own id (Auth dedupes on this)
                .correlationId(event.getEventId())   // links back to the registration event
                .userId(event.getUserId())
                .status(status)
                .failureCode(failureCode)
                .occurredAt(Instant.now())
                .schemaVersion(1)
                .build());
    }
}