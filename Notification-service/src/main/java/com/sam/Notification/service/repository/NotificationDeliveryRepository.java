package com.sam.Notification.service.repository;


import com.sam.Notification.service.domin.NotificationDelivery;
import com.sam.Notification.service.utility.DeliveryStatus;
import com.sam.Notification.service.utility.NotificationChannel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface NotificationDeliveryRepository
        extends JpaRepository<NotificationDelivery, UUID> {

    List<NotificationDelivery> findByNotificationId(UUID notificationId);

    boolean existsByNotificationIdAndChannel(
            UUID notificationId,
            NotificationChannel channel
    );

    List<NotificationDelivery> findByStatusAndNextRetryAtBefore(
            DeliveryStatus status,
            Instant time
    );
}
