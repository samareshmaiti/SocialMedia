package com.sam.profile.service.kafka;

import com.sam.profile.domain.kafka.UserRegistrationEvent;

public interface RegistrationEventHandler {
    void handle(UserRegistrationEvent event);
}