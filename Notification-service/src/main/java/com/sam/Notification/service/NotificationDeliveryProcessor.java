package com.sam.Notification.service;

import com.sam.Notification.domin.NotificationDelivery;
import com.sam.Notification.repository.NotificationDeliveryRepository;
import com.sam.Notification.service.NotificationRetryService.RetryResult;
import com.sam.Notification.utility.DeliveryFailureType;
import com.sam.Notification.utility.DeliveryStatus;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationDeliveryProcessor {

    private final NotificationDeliveryRepository deliveryRepository;
    private final NotificationChannelFactory channelFactory;
    private final NotificationRetryService retryService;
    private final NotificationDeliveryResultService resultService;

    public void process(UUID deliveryId, UUID expectedLockToken) {

        NotificationDelivery delivery =
                deliveryRepository.findByIdWithNotification(deliveryId)
                        .orElse(null);

        if (delivery == null) {
            log.warn("Delivery {} not found", deliveryId);
            return;
        }

        if (!ownsLease(delivery, expectedLockToken)) {
            log.warn(
                    "Delivery {} is no longer owned by this worker",
                    deliveryId
            );
            return;
        }

        try {
            NotificationChannelStrategy strategy =
                    channelFactory.getStrategy(delivery.getChannel());

            // Provider call happens outside a database transaction.
            strategy.send(delivery);

            resultService.markSuccessful(
                    deliveryId,
                    expectedLockToken
            );

        } catch (Exception exception) {

            log.error(
                    "Delivery {} failed through {}",
                    deliveryId,
                    delivery.getChannel(),
                    exception
            );

            DeliveryFailureType failureType =
                    classifyFailure(exception);

            RetryResult result = retryService.calculateRetry(
                    delivery,
                    failureType,
                    exception.getMessage()
            );

            resultService.markFailed(
                    deliveryId,
                    expectedLockToken,
                    result
            );
        }
    }

    private boolean ownsLease(
            NotificationDelivery delivery,
            UUID expectedLockToken
    ) {

        return expectedLockToken != null
                && expectedLockToken.equals(delivery.getLockToken())
                && delivery.getStatus() == DeliveryStatus.PROCESSING
                && delivery.getLockedUntil() != null
                && delivery.getLockedUntil().isAfter(Instant.now());
    }

    private DeliveryFailureType classifyFailure(Exception exception) {

        if (exception instanceof IllegalArgumentException
                || exception instanceof UnsupportedOperationException) {
            return DeliveryFailureType.PERMANENT;
        }

        return DeliveryFailureType.TRANSIENT;
    }
}