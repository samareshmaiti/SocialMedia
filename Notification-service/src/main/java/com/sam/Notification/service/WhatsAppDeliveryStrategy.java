package com.sam.Notification.service;

import com.sam.Notification.domin.NotificationDelivery;
import com.sam.Notification.utility.NotificationChannel;

import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Component;

@Component
@Slf4j
public class WhatsAppDeliveryStrategy implements NotificationChannelStrategy {

    @Override
    public NotificationChannel getChannel() {
        return NotificationChannel.WHATSAPP;
    }

    @Override
    public void send(NotificationDelivery delivery) {

        if (delivery == null) {
            throw new IllegalArgumentException(
                    "Notification delivery cannot be null"
            );
        }

        throw new UnsupportedOperationException(
                "WhatsApp provider is not configured yet"
        );
    }
}
