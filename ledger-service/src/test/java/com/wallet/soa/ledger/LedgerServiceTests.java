package com.wallet.soa.ledger;

import com.wallet.soa.ledger.dto.AuditReportResponse;
import com.wallet.soa.ledger.dto.LedgerBatchRequest;
import com.wallet.soa.ledger.dto.LedgerEntryResponse;
import com.wallet.soa.ledger.dto.WalletLedgerSummary;
import com.wallet.soa.ledger.exception.UnbalancedLedgerException;
import com.wallet.soa.ledger.model.EntryType;
import com.wallet.soa.ledger.service.LedgerService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Tag("unit")
@Tag("integration")
@Tag("ledger")
class LedgerServiceTests {

    @Autowired
    private LedgerService ledgerService;

    @Test
    void testBalancedDoubleEntryAndAudit() {
        String txnId = "TXN-TEST-LEDGER-001";
        LedgerBatchRequest request = LedgerBatchRequest.builder()
                .transactionId(txnId)
                .entries(List.of(
                        LedgerBatchRequest.LedgerItemRequest.builder()
                                .walletId(101L)
                                .entryType(EntryType.DEBIT)
                                .amount(new BigDecimal("750.00"))
                                .currency("INR")
                                .description("Transfer out")
                                .build(),
                        LedgerBatchRequest.LedgerItemRequest.builder()
                                .walletId(102L)
                                .entryType(EntryType.CREDIT)
                                .amount(new BigDecimal("750.00"))
                                .currency("INR")
                                .description("Transfer in")
                                .build()
                ))
                .build();

        List<LedgerEntryResponse> saved = ledgerService.recordDoubleEntry(request);
        assertEquals(2, saved.size());

        // Audit Parity Check
        AuditReportResponse audit = ledgerService.auditTransaction(txnId);
        assertTrue(audit.isBalanced());
        assertEquals("VERIFIED_BALANCED", audit.getAuditStatus());
        assertEquals(0, new BigDecimal("750.00").compareTo(audit.getTotalDebit()));
        assertEquals(0, new BigDecimal("750.00").compareTo(audit.getTotalCredit()));

        // Wallet Ledger Summary
        WalletLedgerSummary summary101 = ledgerService.getWalletLedgerSummary(101L);
        assertEquals(0, new BigDecimal("750.00").compareTo(summary101.getTotalDebits()));
    }

    @Test
    void testUnbalancedLedgerRejection() {
        String txnId = "TXN-TEST-UNBALANCED-999";
        LedgerBatchRequest request = LedgerBatchRequest.builder()
                .transactionId(txnId)
                .entries(List.of(
                        LedgerBatchRequest.LedgerItemRequest.builder()
                                .walletId(101L)
                                .entryType(EntryType.DEBIT)
                                .amount(new BigDecimal("1000.00"))
                                .currency("INR")
                                .description("Debit amount")
                                .build(),
                        LedgerBatchRequest.LedgerItemRequest.builder()
                                .walletId(102L)
                                .entryType(EntryType.CREDIT)
                                .amount(new BigDecimal("900.00")) // Unbalanced credit!
                                .currency("INR")
                                .description("Mismatched credit")
                                .build()
                ))
                .build();

        assertThrows(UnbalancedLedgerException.class, () -> ledgerService.recordDoubleEntry(request));
    }

    @Test
    void testAuditNonExistentTransaction() {
        assertThrows(IllegalArgumentException.class, () -> ledgerService.auditTransaction("TXN-NON-EXISTENT-404"));
    }

    @Test
    void testLedgerImmutabilityPreventUpdateAndDelete() {
        com.wallet.soa.ledger.model.LedgerEntry entry = com.wallet.soa.ledger.model.LedgerEntry.builder()
                .transactionId("TXN-IMMUTABLE-001")
                .walletId(1L)
                .entryType(EntryType.DEBIT)
                .amount(new BigDecimal("100.00"))
                .build();

        assertThrows(IllegalStateException.class, entry::preventUpdate);
        assertThrows(IllegalStateException.class, entry::preventDelete);
    }
}
