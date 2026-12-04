
package com.sam.Notification.service;

import com.sam.Notification.domin.Notification;
import com.sam.Notification.domin.NotificationDelivery;

import com.sam.Notification.repository.NotificationDeliveryRepository;

import com.sam.Notification.utility.DeliveryStatus;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationDeliveryService {

    private static final int MAX_ATTEMPTS = 3;

    private final NotificationDeliveryRepository deliveryRepository;
    private final EmailService emailService;

    // Find and process pending deliveries
    public void processPendingDeliveries() {

        List<NotificationDelivery> deliveries =
                deliveryRepository.findReadyDeliveries(
                        List.of(
                                DeliveryStatus.PENDING,
                                DeliveryStatus.RETRYING
                        ),
                        Instant.now()
                );

        for (NotificationDelivery delivery : deliveries) {

            try {
                processDelivery(delivery.getId());

            } catch (Exception exception) {

                log.error(
                        "Delivery processing failed. deliveryId={}",
                        delivery.getId(),
                        exception
                );
            }
        }
    }

    // Process an individual notification delivery
    @Transactional
    public void processDelivery(UUID deliveryId) {

        NotificationDelivery delivery =
                deliveryRepository.findById(deliveryId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Delivery not found: " + deliveryId
                                )
                        );

        // Ignore deliveries that are not ready
        if (delivery.getStatus() != DeliveryStatus.PENDING &&
                delivery.getStatus() != DeliveryStatus.RETRYING) {
            return;
        }

        delivery.setStatus(DeliveryStatus.PROCESSING);

        delivery.setAttemptCount(
                delivery.getAttemptCount() == 0
                        ? 1
                        : delivery.getAttemptCount() + 1
        );

        delivery.setLastAttemptAt(Instant.now());

        deliveryRepository.save(delivery);

        try {

            Notification notification = delivery.getNotification();

            switch (delivery.getChannel()) {

                case IN_APP -> processInAppDelivery(delivery);

                case EMAIL -> processEmailDelivery(
                        delivery,
                        notification
                );

                case PUSH -> throw new UnsupportedOperationException(
                        "Push delivery is not implemented yet"
                );

                default -> throw new IllegalArgumentException(
                        "Unsupported notification channel: "
                                + delivery.getChannel()
                );
            }

            deliveryRepository.save(delivery);

            log.info(
                    "Notification delivery processed. deliveryId={}, channel={}",
                    delivery.getId(),
                    delivery.getChannel()
            );

        } catch (Exception exception) {

            handleDeliveryFailure(delivery, exception);
        }
    }

    // IN_APP notification is already stored in PostgreSQL
    private void processInAppDelivery(NotificationDelivery delivery) {

        delivery.setStatus(DeliveryStatus.SENT);
        delivery.setSentAt(Instant.now());

        log.info(
                "In-app notification persisted. deliveryId={}",
                delivery.getId()
        );
    }

    // Send registration welcome email
    private void processEmailDelivery(
            NotificationDelivery delivery,
            Notification notification
    ) {

        String recipient = delivery.getRecipient();

        if (recipient == null || recipient.isBlank()) {
            throw new IllegalArgumentException(
                    "Email recipient is missing"
            );
        }

        emailService.sendWelcomeEmail(
                recipient,
                "User",
                notification.getTitle(),
                notification.getMessage()
        );

        /*
         * IMPORTANT:
         * Your existing EmailService method uses @Async void.
         * Therefore, this only confirms that the email task was submitted,
         * not that the email provider successfully sent it.
         */
        delivery.setStatus(DeliveryStatus.SENT);
        delivery.setSentAt(Instant.now());
    }

    // Handle delivery failures and schedule retries
    private void handleDeliveryFailure(
            NotificationDelivery delivery,
            Exception exception
    ) {

        log.error(
                "Notification delivery failed. deliveryId={}",
                delivery.getId(),
                exception
        );

        delivery.setFailureReason(exception.getMessage());

        if (delivery.getAttemptCount() < MAX_ATTEMPTS) {

            delivery.setStatus(DeliveryStatus.RETRYING);

            long retryDelaySeconds =
                    60L * (1L << (delivery.getAttemptCount() - 1));

            delivery.setNextRetryAt(
                    Instant.now().plusSeconds(retryDelaySeconds)
            );

            log.warn(
                    "Delivery retry scheduled. deliveryId={}, nextRetryAt={}",
                    delivery.getId(),
                    delivery.getNextRetryAt()
            );

        } else {

            delivery.setStatus(DeliveryStatus.FAILED);

            log.error(
                    "Maximum delivery attempts reached. deliveryId={}",
                    delivery.getId()
            );
        }

        deliveryRepository.save(delivery);
    }
}
