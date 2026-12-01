package com.sam.auth.service;

import com.sam.auth.domain.kafka.ProfileACKEvent;
import com.sam.auth.domain.models.UserDetails;
import com.sam.auth.repository.UserAuthenticationRepo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserProfileStatusService {

    private final UserAuthenticationRepo userRepository;

    @Transactional
    public void processProfileACK(ProfileACKEvent event) {

        // 1. Validate event
        if (event == null || event.getEventId() == null || event.getCorrelationId() == null || event.getUserId() == null || event.getStatus() == null) {
            throw new IllegalArgumentException("Invalid Profile ACK event: required fields are missing");
        }

        // 2. Find the user
        UUID userId = event.getUserId();

        UserDetails user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalStateException(
                        "User not found for Profile ACK: " + userId
                ));

        // 3. Prevent overwriting an already completed profile status
        if (!"PENDING".equals(user.getProfileStatus())) {
            log.info("Ignoring Profile ACK because user profile is not PENDING. userId={}, profileStatus={}",
                    userId, user.getProfileStatus());
            return;
        }
        // 4. Update profile status
        switch (event.getStatus()) {

            case SUCCESS:
                user.setProfileStatus("CREATED");
                break;

            case REJECTED:
                user.setProfileStatus("FAILED");
                break;

            default:
                throw new IllegalArgumentException(
                        "Unsupported Profile ACK status: " + event.getStatus()
                );
        }

        userRepository.save(user);
        log.info("User profile status updated. userId={}, profileStatus={}", userId, user.getProfileStatus());
    }
}