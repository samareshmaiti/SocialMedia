package com.sam.Notification.service.domin;



import com.sam.Notification.service.utility.DeliveryStatus;
import com.sam.Notification.service.utility.NotificationAckStatus;

import java.time.Instant;
import java.util.Map;

public record NotificationAckEvent(

        String eventId,

        String eventType,

        Integer eventVersion,

        String correlationId,

        String originalEventId,

        String originalSource,

        String userId,

        NotificationAckStatus status,

        Map<String, DeliveryStatus> channels,

        String failureReason,

        Instant processedAt

) {
}
