
package com.sam.Notification.service;

import com.sam.Notification.domin.NotificationEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class UserRegisteredEventHandler
        implements NotificationEventHandler {

    private final NotificationCreationService notificationCreationService;

    @Override
    public boolean supports(String eventType) {
        return "USER_REGISTERED".equals(eventType);
    }

    @Override
    public void handle(NotificationEvent event) {

        String firstName = "User";

        if (event.getData() != null &&
                event.getData().get("firstName") != null) {

            firstName = event.getData()
                    .get("firstName")
                    .toString()
                    .trim();
        }

        String title = "Welcome!";

        String message = "Hello " + firstName
                + ", welcome to our platform. "
                + "We're happy to have you with us!";

        notificationCreationService.createWelcomeNotification(
                event,
                title,
                message
        );

        log.info(
                "User registration event handled successfully. userId={}, eventId={}",
                event.getUserId(),
                event.getEventId()
        );
    }
}
