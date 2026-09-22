package com.wallet.soa.ledger.dto;

import com.wallet.soa.ledger.model.EntryType;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LedgerEntryResponse {
    private Long id;
    private String transactionId;
    private Long walletId;
    private EntryType entryType;
    private BigDecimal amount;
    private String currency;
    private String description;
    private LocalDateTime timestamp;
}
