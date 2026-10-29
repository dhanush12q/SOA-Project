package com.wallet.soa.notification.controller;

import com.wallet.soa.notification.dto.NotificationRequest;
import com.wallet.soa.notification.dto.NotificationResponse;
import com.wallet.soa.notification.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@Tag(name = "Notifications", description = "Financial events notification dispatch and user activity log")
public class NotificationController {

    private final NotificationService notificationService;

    @PostMapping
    @Operation(summary = "Send notification", description = "Dispatches a transaction/deposit/withdrawal notification")
    public ResponseEntity<NotificationResponse> sendNotification(@Valid @RequestBody NotificationRequest request) {
        NotificationResponse response = notificationService.sendNotification(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /** GET /api/notifications/my — current user's notifications */
    @GetMapping("/my")
    @Operation(summary = "Get my notifications", description = "Retrieves notifications for the currently authenticated user")
    public ResponseEntity<List<NotificationResponse>> getMyNotifications(
            @RequestHeader(value = "X-User-Id", required = false) Long userId
    ) {
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(notificationService.getNotificationsByUser(userId));
    }

    /** GET /api/notifications/unread-count — unread count for current user */
    @GetMapping("/unread-count")
    @Operation(summary = "Get unread notification count", description = "Returns count of unread notifications for the current user")
    public ResponseEntity<Long> getUnreadCount(
            @RequestHeader(value = "X-User-Id", required = false) Long userId
    ) {
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        long count = notificationService.getNotificationsByUser(userId)
                .stream().filter(n -> !n.isReadStatus()).count();
        return ResponseEntity.ok(count);
    }

    /** PUT /api/notifications/read-all — mark all as read for current user */
    @PutMapping("/read-all")
    @Operation(summary = "Mark all notifications as read", description = "Marks all notifications as read for the current user")
    public ResponseEntity<Void> markAllAsRead(
            @RequestHeader(value = "X-User-Id", required = false) Long userId
    ) {
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        notificationService.getNotificationsByUser(userId)
                .forEach(n -> notificationService.markAsRead(n.getId()));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/user/{userId}")
    @Operation(summary = "Get user notifications", description = "Retrieves real-time notification alerts for a user")
    public ResponseEntity<List<NotificationResponse>> getNotificationsByUser(@PathVariable Long userId) {
        return ResponseEntity.ok(notificationService.getNotificationsByUser(userId));
    }

    @PutMapping("/{id}/read")
    @Operation(summary = "Mark notification as read", description = "Updates notification read status")
    public ResponseEntity<Void> markAsRead(@PathVariable Long id) {
        notificationService.markAsRead(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    @Operation(summary = "Admin: List all notifications", description = "Retrieves system-wide notification stream")
    public ResponseEntity<List<NotificationResponse>> getAllNotifications(
            @RequestHeader(value = "X-User-Role", required = false) String role
    ) {
        if (role == null || !role.contains("ADMIN")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(notificationService.getAllNotifications());
    }
}
