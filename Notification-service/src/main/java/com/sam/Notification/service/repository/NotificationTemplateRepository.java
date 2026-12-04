package com.sam.Notification.service.repository;

import com.sam.Notification.service.domin.NotificationTemplate;
import com.sam.Notification.service.utility.NotificationChannel;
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
