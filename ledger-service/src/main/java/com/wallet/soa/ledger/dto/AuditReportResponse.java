package com.wallet.soa.ledger.dto;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditReportResponse {
    private String transactionId;
    private BigDecimal totalDebit;
    private BigDecimal totalCredit;
    private boolean balanced; // true if totalDebit == totalCredit
    private int entryCount;
    private List<LedgerEntryResponse> entries;
    private String auditStatus; // VERIFIED_BALANCED, DISCREPANCY_DETECTED
}
