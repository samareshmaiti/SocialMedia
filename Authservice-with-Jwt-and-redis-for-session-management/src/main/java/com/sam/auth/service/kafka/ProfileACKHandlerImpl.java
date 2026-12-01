package com.sam.auth.service.kafka;

import com.sam.auth.domain.kafka.ProfileACKEvent;
import com.sam.auth.service.UserProfileStatusService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProfileACKHandlerImpl implements ProfileACKHandler {

    private final InboxService inboxService;
    private final UserProfileStatusService userProfileStatusService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void handleWithInbox(
            String consumerName,
            ProfileACKEvent event
    ) {
        boolean isNew = inboxService.markIfNew(
                consumerName,
                event.getEventId()
        );

        if (!isNew) {
            return;
        }

        userProfileStatusService.processProfileACK(event);
    }
}