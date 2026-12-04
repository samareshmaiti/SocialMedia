package com.sam.Notification.service;


import com.sam.Notification.utility.NotificationChannel;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
@Slf4j
public class NotificationChannelFactory {

    private final Map<NotificationChannel, NotificationChannelStrategy>
            strategies = new EnumMap<>(NotificationChannel.class);

    public NotificationChannelFactory(
            List<NotificationChannelStrategy> strategyList
    ) {

        for (NotificationChannelStrategy strategy : strategyList) {

            NotificationChannel channel = strategy.getChannel();

            if (channel == null) {
                throw new IllegalStateException(
                        "Notification strategy returned a null channel: "
                                + strategy.getClass().getName()
                );
            }

            NotificationChannelStrategy existing =
                    strategies.putIfAbsent(channel, strategy);

            if (existing != null) {
                throw new IllegalStateException(
                        "Multiple strategies registered for channel: "
                                + channel
                );
            }

            log.info(
                    "Registered notification strategy: {} -> {}",
                    channel,
                    strategy.getClass().getSimpleName()
            );
        }
    }

    public NotificationChannelStrategy getStrategy(
            NotificationChannel channel
    ) {

        if (channel == null) {
            throw new IllegalArgumentException(
                    "Notification channel cannot be null"
            );
        }

        NotificationChannelStrategy strategy =
                strategies.get(channel);

        if (strategy == null) {
            throw new IllegalStateException(
                    "No delivery strategy configured for channel: "
                            + channel
            );
        }

        return strategy;
    }
}
