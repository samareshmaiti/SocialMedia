package com.sam.Notification.utility;

import com.sam.Notification.service.NotificationDeliveryService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationDeliveryScheduler {

    private final NotificationDeliveryService deliveryService;

    @Scheduled(fixedDelay = 10000)
    public void processDeliveries() {

        log.debug("Checking pending notification deliveries");

        deliveryService.processPendingDeliveries();
    }
}
