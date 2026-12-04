package com.sam.Notification.service;

import com.sam.Notification.repository.NotificationDeliveryRepository;
import com.sam.Notification.service.NotificationRetryService.RetryResult;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationDeliveryResultService {

    private final NotificationDeliveryRepository deliveryRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean markSuccessful(
            UUID deliveryId,
            UUID lockToken
    ) {

        Instant now = Instant.now();

        int updated = deliveryRepository.completeDelivery(
                deliveryId,
                lockToken,
                now
        );

        if (updated == 0) {
            log.warn(
                    "Could not complete delivery {} because lease ownership changed",
                    deliveryId
            );
            return false;
        }

        log.info("Delivery {} marked as SENT", deliveryId);

        return true;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean markFailed(
            UUID deliveryId,
            UUID lockToken,
            RetryResult result
    ) {

        int updated = deliveryRepository.failDelivery(
                deliveryId,
                lockToken,
                result.status().name(),
                result.reason(),
                result.nextRetryAt(),
                result.now()
        );

        if (updated == 0) {
            log.warn(
                    "Could not update failed delivery {} because lease ownership changed",
                    deliveryId
            );
            return false;
        }

        log.info(
                "Delivery {} updated to {}",
                deliveryId,
                result.status()
        );

        return true;
    }
}