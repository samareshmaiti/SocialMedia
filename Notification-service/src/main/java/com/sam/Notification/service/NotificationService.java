package com.sam.Notification.service;

import com.sam.Notification.domin.NotificationResponse;
import org.springframework.stereotype.Service;


import com.sam.Notification.domin.Notification;
import com.sam.Notification.repository.NotificationRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;

    /**
     * Get paginated notifications belonging to the authenticated user.
     */
    @Transactional(readOnly = true)
    public Page<NotificationResponse> getNotifications(
            String userId,
            int page,
            int size
    ) {

        if (page < 0) {
            throw new IllegalArgumentException("Page cannot be negative");
        }

        if (size < 1 || size > 50) {
            throw new IllegalArgumentException(
                    "Page size must be between 1 and 50"
            );
        }

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        return notificationRepository
                .findByUserIdOrderByCreatedAtDesc(userId, pageable)
                .map(NotificationResponse::from);
    }

    /**
     * Get unread notification count.
     */
    @Transactional(readOnly = true)
    public long getUnreadCount(String userId) {
        return notificationRepository.countByUserIdAndReadAtIsNull(userId);
    }

    /**
     * Mark one notification as read.
     */
    @Transactional
    public NotificationResponse markAsRead(
            UUID notificationId,
            String userId
    ) {

        Notification notification = notificationRepository
                .findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Notification not found"
                ));

        if (notification.getReadAt() == null) {
            notification.setReadAt(Instant.now());
            notificationRepository.save(notification);
        }

        return NotificationResponse.from(notification);
    }

    /**
     * Mark all unread notifications as read.
     */
    @Transactional
    public int markAllAsRead(String userId) {

        Instant now = Instant.now();

        return notificationRepository.markAllAsRead(userId, now);
    }
}
