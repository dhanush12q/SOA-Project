package com.wallet.soa.ledger.dto;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WalletLedgerSummary {
    private Long walletId;
    private BigDecimal totalDebits;
    private BigDecimal totalCredits;
    private BigDecimal netCalculatedBalance; // Credits - Debits
    private int totalPostings;
}
