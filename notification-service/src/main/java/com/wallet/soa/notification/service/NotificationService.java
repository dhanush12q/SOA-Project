package com.wallet.soa.notification.service;

import com.wallet.soa.notification.dto.NotificationRequest;
import com.wallet.soa.notification.dto.NotificationResponse;
import com.wallet.soa.notification.model.Notification;
import com.wallet.soa.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final NotificationRepository notificationRepository;

    @Transactional
    public NotificationResponse sendNotification(NotificationRequest request) {
        log.info("==========================================================================");
        log.info("🔔 [REAL-TIME NOTIFICATION DISPATCH]");
        log.info("Recipient User ID: {}", request.getUserId());
        log.info("Event Type       : {}", request.getType());
        log.info("Title            : {}", request.getTitle());
        log.info("Message          : {}", request.getMessage());
        log.info("Amount           : ₹{}", request.getAmount() != null ? request.getAmount() : "0.00");
        log.info("Reference ID     : {}", request.getReferenceId());
        log.info("==========================================================================");

        Notification notification = Notification.builder()
                .userId(request.getUserId())
                .type(request.getType())
                .title(request.getTitle())
                .message(request.getMessage())
                .amount(request.getAmount())
                .referenceId(request.getReferenceId())
                .readStatus(false)
                .build();

        Notification saved = notificationRepository.save(notification);
        return mapToResponse(saved);
    }

    public List<NotificationResponse> getNotificationsByUser(Long userId) {
        return notificationRepository.findByUserIdOrderByTimestampDesc(userId)
                .stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    public List<NotificationResponse> getAllNotifications() {
        return notificationRepository.findAll()
                .stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    @Transactional
    public void markAsRead(Long id) {
        notificationRepository.findById(id).ifPresent(n -> {
            n.setReadStatus(true);
            notificationRepository.save(n);
        });
    }

    private NotificationResponse mapToResponse(Notification n) {
        return NotificationResponse.builder()
                .id(n.getId())
                .userId(n.getUserId())
                .type(n.getType())
                .title(n.getTitle())
                .message(n.getMessage())
                .amount(n.getAmount())
                .referenceId(n.getReferenceId())
                .readStatus(n.isReadStatus())
                .timestamp(n.getTimestamp())
                .build();
    }
}
