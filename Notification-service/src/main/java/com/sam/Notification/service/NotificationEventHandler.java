package com.sam.Notification.service;

import com.sam.Notification.domin.NotificationEvent;

public interface NotificationEventHandler {

    boolean supports(String eventType);

    void handle(NotificationEvent event);
}
