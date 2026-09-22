package com.wallet.soa.transaction.dto;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LedgerEntryDto {

    private String transactionId;
    private List<EntryItem> entries;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class EntryItem {
        private Long walletId;
        private String entryType; // DEBIT or CREDIT
        private BigDecimal amount;
        private String currency;
        private String description;
    }
}
