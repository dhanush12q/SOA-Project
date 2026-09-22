package com.wallet.soa.transaction.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "pending_ledger_sync")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PendingLedgerSync {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String transactionId;

    @Column(nullable = false)
    private Long sourceWalletId;

    @Column(nullable = false)
    private Long targetWalletId;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    private String description;

    @Builder.Default
    private int retryCount = 0;

    @Builder.Default
    private String status = "PENDING"; // PENDING, SYNCED, FAILED

    private String lastError;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}
