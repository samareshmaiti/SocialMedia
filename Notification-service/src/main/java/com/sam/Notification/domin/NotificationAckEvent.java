package com.sam.Notification.domin;



import com.sam.Notification.utility.DeliveryStatus;
import com.sam.Notification.utility.NotificationAckStatus;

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
