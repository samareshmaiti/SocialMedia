package com.sam.Notification.service.repository;

import com.sam.Notification.service.domin.DeviceToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DeviceTokenRepository
        extends JpaRepository<DeviceToken, UUID> {

    List<DeviceToken> findByUserIdAndActiveTrue(String userId);

    Optional<DeviceToken> findByToken(String token);

    List<DeviceToken> findByUserId(String userId);
}
