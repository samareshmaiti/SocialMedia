
package com.sam.Notification.service;

import com.sam.Notification.domin.NotificationDelivery;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationDeliveryWorker {

    private final NotificationDeliveryService deliveryService;
    private final NotificationDeliveryProcessor deliveryProcessor;

    @Scheduled(fixedDelayString =
            "${notification.delivery.fixed-delay-ms:10000}")
    public void processDeliveries() {

        List<NotificationDelivery> deliveries;

        try {
            deliveries = deliveryService.claimReadyDeliveries();
        } catch (Exception exception) {
            log.error(
                    "Unable to claim notification deliveries",
                    exception
            );
            return;
        }

        if (deliveries.isEmpty()) {
            return;
        }

        log.info(
                "Claimed {} notification deliveries",
                deliveries.size()
        );

        for (NotificationDelivery delivery : deliveries) {

            try {
                deliveryProcessor.process(
                        delivery.getId(),
                        delivery.getLockToken()
                );

            } catch (Exception exception) {

                log.error(
                        "Failed to process notification delivery {}",
                        delivery.getId(),
                        exception
                );
            }
        }
    }
}
