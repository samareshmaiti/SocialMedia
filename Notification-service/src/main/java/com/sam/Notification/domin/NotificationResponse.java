package com.sam.Notification.domin;

import com.sam.Notification.domin.Notification;
import com.sam.Notification.utility.NotificationPriority;

import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(
        UUID id,
        String title,
        String message,
        String eventType,
        NotificationPriority priority,
        Instant createdAt,
        Instant readAt,
        boolean read
) {
    public static NotificationResponse from(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getTitle(),
                notification.getMessage(),
                notification.getEventType(),
                notification.getPriority(),
                notification.getCreatedAt(),
                notification.getReadAt(),
                notification.getReadAt() != null
        );
    }
}