package com.sam.auth.service.kafka;

import com.sam.auth.domain.kafka.ProfileACKEvent;

public interface ProfileACKHandler {
    void handleWithInbox(
            String consumerName,
            ProfileACKEvent event
    );
}