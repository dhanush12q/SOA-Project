package com.wallet.soa.notification.dto;

import com.wallet.soa.notification.model.NotificationType;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationResponse {
    private Long id;
    private Long userId;
    private NotificationType type;
    private String title;
    private String message;
    private BigDecimal amount;
    private String referenceId;
    private boolean readStatus;
    private LocalDateTime timestamp;
}
