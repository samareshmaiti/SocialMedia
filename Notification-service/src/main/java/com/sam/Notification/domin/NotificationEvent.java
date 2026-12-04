package com.sam.Notification.domin;



import com.sam.Notification.utility.NotificationChannel;
import com.sam.Notification.utility.NotificationPriority;
import lombok.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@ToString
public class NotificationEvent{

        private String eventId;
        private String eventType;
        private Integer eventVersion;
        private Instant occurredAt;
        private String source;
        private String correlationId;
        private String userId;
        private String language;
        private NotificationPriority priority;
        private List<NotificationChannel> channels;
        private Map< String, Object> data;


}
