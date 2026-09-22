package com.wallet.soa.transaction.dto;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationDto {
    private Long userId;
    private String type; // TRANSFER_SENT, TRANSFER_RECEIVED, DEPOSIT, WITHDRAWAL
    private String title;
    private String message;
    private BigDecimal amount;
    private String referenceId;
}
