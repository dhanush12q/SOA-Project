package com.wallet.soa.ledger.controller;

import com.wallet.soa.ledger.dto.*;
import com.wallet.soa.ledger.service.LedgerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ledger")
@RequiredArgsConstructor
@Tag(name = "Financial Ledger", description = "Double-entry immutable bookkeeping, balance reconciliation, and audit verification")
public class LedgerController {

    private final LedgerService ledgerService;

    @PostMapping("/entries")
    @Operation(summary = "Record double-entry ledger batch", description = "Atomically records balanced debit and credit entries. Rejects unbalanced batches.")
    public ResponseEntity<List<LedgerEntryResponse>> recordEntries(@Valid @RequestBody LedgerBatchRequest request) {
        List<LedgerEntryResponse> entries = ledgerService.recordDoubleEntry(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(entries);
    }

    @GetMapping("/transaction/{transactionId}")
    @Operation(summary = "Get ledger entries by transaction ID", description = "Retrieves all debit and credit entries associated with a transaction")
    public ResponseEntity<List<LedgerEntryResponse>> getEntriesByTransaction(@PathVariable String transactionId) {
        return ResponseEntity.ok(ledgerService.getEntriesByTransactionId(transactionId));
    }

    @GetMapping("/wallet/{walletId}")
    @Operation(summary = "Get ledger entries by wallet ID", description = "Retrieves complete ledger journal for a wallet")
    public ResponseEntity<List<LedgerEntryResponse>> getEntriesByWallet(@PathVariable Long walletId) {
        return ResponseEntity.ok(ledgerService.getEntriesByWalletId(walletId));
    }

    @GetMapping("/audit/{transactionId}")
    @Operation(summary = "Audit transaction parity", description = "Validates that Total Debit == Total Credit and returns audit report")
    public ResponseEntity<AuditReportResponse> auditTransaction(@PathVariable String transactionId) {
        return ResponseEntity.ok(ledgerService.auditTransaction(transactionId));
    }

    @GetMapping("/audit/wallet/{walletId}")
    @Operation(summary = "Audit wallet balance from ledger journal", description = "Calculates net balance directly from immutable ledger debits and credits")
    public ResponseEntity<WalletLedgerSummary> getWalletLedgerSummary(@PathVariable Long walletId) {
        return ResponseEntity.ok(ledgerService.getWalletLedgerSummary(walletId));
    }

    @GetMapping("/entries")
    @Operation(summary = "Admin: Get all ledger entries", description = "Retrieves full system ledger journal")
    public ResponseEntity<List<LedgerEntryResponse>> getAllEntries(
            @RequestHeader(value = "X-User-Role", required = false) String role
    ) {
        if (role != null && !role.contains("ADMIN")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(ledgerService.getAllEntries());
    }
}
