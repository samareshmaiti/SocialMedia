package com.sam.Notification.service;

import com.sam.Notification.domin.NotificationDelivery;
import com.sam.Notification.utility.NotificationChannel;

public interface NotificationChannelStrategy {

    /**
     * Identifies which notification channel this strategy handles.
     */
    NotificationChannel getChannel();

    /**
     * Executes delivery through the corresponding provider.
     *
     * @param delivery notification delivery details
     * @throws Exception when delivery fails
     */
    void send(NotificationDelivery delivery) throws Exception;
}
