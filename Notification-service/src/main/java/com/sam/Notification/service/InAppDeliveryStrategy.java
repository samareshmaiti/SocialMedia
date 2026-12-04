package com.sam.Notification.service;

import com.sam.Notification.domin.Notification;
import com.sam.Notification.domin.NotificationDelivery;
import com.sam.Notification.repository.NotificationRepository;
import com.sam.Notification.utility.NotificationChannel;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class InAppDeliveryStrategy implements NotificationChannelStrategy {

    private final NotificationRepository notificationRepository;

    @Override
    public NotificationChannel getChannel() {
        return NotificationChannel.IN_APP;
    }

    @Override
    public void send(NotificationDelivery delivery) {

        if (delivery == null) {
            throw new IllegalArgumentException(
                    "Notification delivery cannot be null"
            );
        }

        Notification notification = delivery.getNotification();

        if (notification == null) {
            throw new IllegalArgumentException(
                    "Notification cannot be null"
            );
        }

        boolean notificationExists =
                notificationRepository.existsById(notification.getId());

        if (!notificationExists) {
            throw new IllegalStateException(
                    "In-app notification does not exist: "
                            + notification.getId()
            );
        }

        log.info(
                "In-app notification {} is available in the user's inbox",
                notification.getId()
        );
    }
}
