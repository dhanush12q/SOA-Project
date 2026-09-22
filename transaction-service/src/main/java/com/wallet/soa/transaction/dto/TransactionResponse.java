package com.wallet.soa.transaction.dto;

import com.wallet.soa.transaction.model.TransactionStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TransactionResponse {
    private String id;
    private Long sourceWalletId;
    private Long targetWalletId;
    private Long sourceUserId;
    private Long targetUserId;
    private BigDecimal amount;
    private String currency;
    private TransactionStatus status;
    private String idempotencyKey;
    private String description;
    private String failureReason;
    private LocalDateTime createdAt;
}
