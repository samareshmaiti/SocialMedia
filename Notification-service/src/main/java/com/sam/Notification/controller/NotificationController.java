package com.sam.Notification.controller;

import com.sam.Notification.domin.NotificationResponse;
import com.sam.Notification.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@CrossOrigin(value = "*")
@RequiredArgsConstructor
@RequestMapping("/api/v1/notification")
@Tag(name = "Notification Management", description = "APIs for retrieving and managing user notifications")
public class NotificationController {

    private final NotificationService notificationService;

        /**
         * Get all notifications for the logged-in user.
         */
        @Operation(
                summary = "Get user notifications",
                description = "Retrieves paginated notifications belonging to the authenticated user, ordered by creation date."
        )
        @ApiResponses({
                @ApiResponse(responseCode = "200", description = "Notifications retrieved successfully"),
                @ApiResponse(responseCode = "400", description = "Invalid pagination parameters", content = @Content),
                @ApiResponse(responseCode = "401", description = "Unauthorized - authentication is required", content = @Content)
        })
        @GetMapping
        public ResponseEntity<Page<NotificationResponse>> getNotifications(
                @Parameter(description = "Page number (zero-based)", example = "0")
                @RequestParam(defaultValue = "0") int page,
                @Parameter(description = "Number of notifications per page (maximum 50)", example = "20")
                @RequestParam(defaultValue = "20") int size,

                Authentication authentication
        ) {

            String userId = authentication.getName();
            return ResponseEntity.ok(notificationService.getNotifications(userId, page, size));
        }

        /**
         * Get unread notification count.
         */
        @Operation(
                summary = "Get unread notification count",
                description = "Returns the total number of unread notifications belonging to the authenticated user."
        )
        @ApiResponses({
                @ApiResponse(
                        responseCode = "200",
                        description = "Unread notification count retrieved successfully"
                ),
                @ApiResponse(
                        responseCode = "401",
                        description = "Unauthorized - authentication is required",
                        content = @Content
                )
        })
        @GetMapping("/unread-count")
        public ResponseEntity<Map<String, Long>> getUnreadCount(
                Authentication authentication
        ) {

            String userId = authentication.getName();

            return ResponseEntity.ok(
                    Map.of(
                            "unreadCount",
                            notificationService.getUnreadCount(userId)
                    )
            );
        }

        /**
         * Mark one notification as read.
         */
        @Operation(
                summary = "Mark notification as read",
                description = "Marks a specific notification as read for the authenticated user."
        )
        @ApiResponses({
                @ApiResponse(
                        responseCode = "200",
                        description = "Notification marked as read successfully",
                        content = @Content(
                                schema = @Schema(implementation = NotificationResponse.class)
                        )
                ),
                @ApiResponse(
                        responseCode = "401",
                        description = "Unauthorized - authentication is required",
                        content = @Content
                ),
                @ApiResponse(
                        responseCode = "404",
                        description = "Notification not found for the authenticated user",
                        content = @Content
                )
        })
        @PatchMapping("/{notificationId}/read")
        public ResponseEntity<NotificationResponse> markAsRead(

                @Parameter(
                        description = "UUID of the notification",
                        required = true,
                        example = "b1c8c5e1-7d2a-4e2c-9a4f-8f8b1e2a1234"
                )
                @PathVariable UUID notificationId,

                Authentication authentication
        ) {

            String userId = authentication.getName();

            return ResponseEntity.ok(
                    notificationService.markAsRead(
                            notificationId,
                            userId
                    )
            );
        }

        /**
         * Mark all notifications as read.
         */
        @Operation(
                summary = "Mark all notifications as read",
                description = "Marks all unread notifications belonging to the authenticated user as read."
        )
        @ApiResponses({
                @ApiResponse(
                        responseCode = "200",
                        description = "Notifications marked as read successfully"
                ),
                @ApiResponse(
                        responseCode = "401",
                        description = "Unauthorized - authentication is required",
                        content = @Content
                )
        })
        @PatchMapping("/read-all")
        public ResponseEntity<Map<String, Integer>> markAllAsRead(
                Authentication authentication
        ) {

            String userId = authentication.getName();

            int updatedCount =
                    notificationService.markAllAsRead(userId);

            return ResponseEntity.ok(
                    Map.of("updatedCount", updatedCount)
            );
        }
    }

