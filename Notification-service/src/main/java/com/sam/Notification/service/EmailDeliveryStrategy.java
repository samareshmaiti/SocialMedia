package com.sam.Notification.service;


import com.sam.Notification.domin.NotificationDelivery;
import com.sam.Notification.service.EmailService;
import com.sam.Notification.service.NotificationChannelStrategy;
import com.sam.Notification.utility.NotificationChannel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class EmailDeliveryStrategy implements NotificationChannelStrategy {

    private final EmailService emailService;

    @Override
    public NotificationChannel getChannel() {
        return NotificationChannel.EMAIL;
    }

    @Override
    public void send(NotificationDelivery delivery) throws Exception {

        if (delivery == null) {
            throw new IllegalArgumentException("Delivery cannot be null");
        }

        if (delivery.getNotification() == null) {
            throw new IllegalArgumentException(
                    "Notification cannot be null"
            );
        }

        String recipient = delivery.getRecipient();

        if (recipient == null || recipient.isBlank()) {
            throw new IllegalArgumentException(
                    "Email recipient cannot be empty"
            );
        }

        String title = delivery.getNotification().getTitle();
        String message = delivery.getNotification().getMessage();

        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException(
                    "Email title cannot be empty"
            );
        }

        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException(
                    "Email message cannot be empty"
            );
        }

        EmailService.EmailSendResult result =
                emailService.sendNotificationEmail(
                        recipient,
                        "User",
                        title,
                        message
                );

        if (!result.successful()) {
            throw new RuntimeException(result.message());
        }

        log.info(
                "Email notification successfully submitted to {}",
                recipient
        );
    }
}