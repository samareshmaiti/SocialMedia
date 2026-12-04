
package com.sam.Notification.service;

import com.sam.Notification.domin.Notification;
import com.sam.Notification.domin.NotificationDelivery;
import com.sam.Notification.domin.NotificationEvent;
import com.sam.Notification.domin.NotificationPreference;
import com.sam.Notification.service.domin.*;
import com.sam.Notification.repository.NotificationDeliveryRepository;
import com.sam.Notification.repository.NotificationPreferenceRepository;
import com.sam.Notification.repository.NotificationRepository;
import com.sam.Notification.utility.DeliveryStatus;
import com.sam.Notification.utility.NotificationChannel;
import com.sam.Notification.utility.NotificationPriority;
import com.sam.Notification.utility.NotificationStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationCreationService {

    private final NotificationRepository notificationRepository;
    private final NotificationDeliveryRepository deliveryRepository;
    private final NotificationPreferenceRepository preferenceRepository;

    @Transactional
    public Notification createWelcomeNotification(
            NotificationEvent event,
            String title,
            String message
    ) {
        // Idempotency check
        if (notificationRepository
                .findBySourceEventId(event.getEventId())
                .isPresent()) {
            return notificationRepository
                    .findBySourceEventId(event.getEventId())
                    .orElseThrow();
        }

        if (!"USER_REGISTERED".equals(event.getEventType())) {
            throw new IllegalArgumentException(
                    "Unsupported event type: " + event.getEventType()
            );
        }

        if (event.getUserId() == null || event.getUserId().isBlank()) {
            throw new IllegalArgumentException("User ID is required");
        }

        Notification notification = Notification.builder()
                .userId(event.getUserId())
                .sourceEventId(event.getEventId())
                .eventType(event.getEventType())
                .title(title)
                .message(message)
                .status(NotificationStatus.CREATED)
                .priority(NotificationPriority.NORMAL)
                .correlationId(event.getCorrelationId())
                .build();

        notification = notificationRepository.save(notification);

        // In-app notification is the default channel.
        createDelivery(
                notification,
                NotificationChannel.IN_APP,
                event.getUserId()
        );

        // Email is created only when the user has enabled it.
        NotificationPreference preference =
                preferenceRepository.findByUserId(event.getUserId())
                        .orElse(null);

        if (preference != null && preference.isEmailEnabled()) {

            String email = getEmail(event);

            if (email != null && !email.isBlank()) {
                createDelivery(
                        notification,
                        NotificationChannel.EMAIL,
                        email
                );
            }
        }

        return notification;
    }

    private void createDelivery(
            Notification notification,
            NotificationChannel channel,
            String recipient
    ) {
        NotificationDelivery delivery = NotificationDelivery.builder()
                .notification(notification)
                .channel(channel)
                .recipient(recipient)
                .status(DeliveryStatus.PENDING)
                .attemptCount(0)
                .build();

        deliveryRepository.save(delivery);
    }

    private String getEmail(NotificationEvent event) {
        if (event.getData() == null) {
            return null;
        }

        Object email = event.getData().get("email");
        return email == null ? null : email.toString();
    }
}
