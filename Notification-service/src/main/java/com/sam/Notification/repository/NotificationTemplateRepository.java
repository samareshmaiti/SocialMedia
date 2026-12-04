package com.sam.Notification.repository;

import com.sam.Notification.domin.NotificationTemplate;
import com.sam.Notification.utility.NotificationChannel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface NotificationTemplateRepository
        extends JpaRepository<NotificationTemplate, UUID> {

    Optional<NotificationTemplate>
    findFirstByEventTypeAndChannelAndLanguageAndActiveTrueOrderByVersionDesc(
            String eventType,
            NotificationChannel channel,
            String language
    );
}
