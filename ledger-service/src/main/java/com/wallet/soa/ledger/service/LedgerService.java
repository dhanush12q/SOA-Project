package com.wallet.soa.ledger.service;

import com.wallet.soa.ledger.dto.*;
import com.wallet.soa.ledger.exception.UnbalancedLedgerException;
import com.wallet.soa.ledger.model.EntryType;
import com.wallet.soa.ledger.model.LedgerEntry;
import com.wallet.soa.ledger.repository.LedgerEntryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class LedgerService {

    private final LedgerEntryRepository ledgerEntryRepository;

    private static final int SCALE = 4;
    private static final RoundingMode ROUNDING = RoundingMode.HALF_EVEN;

    @Transactional
    public List<LedgerEntryResponse> recordDoubleEntry(LedgerBatchRequest request) {
        if (ledgerEntryRepository.existsByTransactionId(request.getTransactionId())) {
            log.warn("Ledger entries already exist for transaction ID: {}. Returning existing entries.", request.getTransactionId());
            return getEntriesByTransactionId(request.getTransactionId());
        }

        BigDecimal totalDebit = BigDecimal.ZERO.setScale(SCALE, ROUNDING);
        BigDecimal totalCredit = BigDecimal.ZERO.setScale(SCALE, ROUNDING);

        List<LedgerEntry> entriesToSave = new ArrayList<>();

        for (LedgerBatchRequest.LedgerItemRequest item : request.getEntries()) {
            BigDecimal amount = item.getAmount().setScale(SCALE, ROUNDING);

            if (item.getEntryType() == EntryType.DEBIT) {
                totalDebit = totalDebit.add(amount);
            } else if (item.getEntryType() == EntryType.CREDIT) {
                totalCredit = totalCredit.add(amount);
            }

            LedgerEntry entry = LedgerEntry.builder()
                    .transactionId(request.getTransactionId())
                    .walletId(item.getWalletId())
                    .entryType(item.getEntryType())
                    .amount(amount)
                    .currency(item.getCurrency() != null ? item.getCurrency() : "INR")
                    .description(item.getDescription())
                    .build();

            entriesToSave.add(entry);
        }

        // DOUBLE-ENTRY LEDGER INVARIANT: Total Debit must strictly equal Total Credit
        if (totalDebit.compareTo(totalCredit) != 0) {
            String errorMsg = String.format("Double-entry bookkeeping invariant violation! Total Debit (₹%s) does not equal Total Credit (₹%s) for Transaction %s.",
                    totalDebit.setScale(2, ROUNDING), totalCredit.setScale(2, ROUNDING), request.getTransactionId());
            log.error(errorMsg);
            throw new UnbalancedLedgerException(errorMsg);
        }

        log.info("Ledger Parity Verified for txn {}: Total Debit = ₹{}, Total Credit = ₹{}. Committing {} entries.",
                request.getTransactionId(), totalDebit.setScale(2, ROUNDING), totalCredit.setScale(2, ROUNDING), entriesToSave.size());

        List<LedgerEntry> saved = ledgerEntryRepository.saveAll(entriesToSave);
        return saved.stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    public List<LedgerEntryResponse> getEntriesByTransactionId(String transactionId) {
        return ledgerEntryRepository.findByTransactionIdOrderByTimestampAsc(transactionId)
                .stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    public List<LedgerEntryResponse> getEntriesByWalletId(Long walletId) {
        return ledgerEntryRepository.findByWalletIdOrderByTimestampDesc(walletId)
                .stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    public List<LedgerEntryResponse> getAllEntries() {
        return ledgerEntryRepository.findAll().stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    public AuditReportResponse auditTransaction(String transactionId) {
        List<LedgerEntry> entries = ledgerEntryRepository.findByTransactionIdOrderByTimestampAsc(transactionId);
        if (entries.isEmpty()) {
            throw new IllegalArgumentException("No ledger entries found for transaction: " + transactionId);
        }

        BigDecimal totalDebit = ledgerEntryRepository.calculateTotalDebitByTransaction(transactionId).setScale(SCALE, ROUNDING);
        BigDecimal totalCredit = ledgerEntryRepository.calculateTotalCreditByTransaction(transactionId).setScale(SCALE, ROUNDING);

        boolean isBalanced = totalDebit.compareTo(totalCredit) == 0;

        return AuditReportResponse.builder()
                .transactionId(transactionId)
                .totalDebit(totalDebit.setScale(2, ROUNDING))
                .totalCredit(totalCredit.setScale(2, ROUNDING))
                .balanced(isBalanced)
                .entryCount(entries.size())
                .entries(entries.stream().map(this::mapToResponse).collect(Collectors.toList()))
                .auditStatus(isBalanced ? "VERIFIED_BALANCED" : "DISCREPANCY_DETECTED")
                .build();
    }

    public WalletLedgerSummary getWalletLedgerSummary(Long walletId) {
        BigDecimal debits = ledgerEntryRepository.calculateTotalDebitByWallet(walletId).setScale(SCALE, ROUNDING);
        BigDecimal credits = ledgerEntryRepository.calculateTotalCreditByWallet(walletId).setScale(SCALE, ROUNDING);
        BigDecimal netCalculated = credits.subtract(debits).setScale(SCALE, ROUNDING);
        List<LedgerEntry> entries = ledgerEntryRepository.findByWalletIdOrderByTimestampDesc(walletId);

        return WalletLedgerSummary.builder()
                .walletId(walletId)
                .totalDebits(debits.setScale(2, ROUNDING))
                .totalCredits(credits.setScale(2, ROUNDING))
                .netCalculatedBalance(netCalculated.setScale(2, ROUNDING))
                .totalPostings(entries.size())
                .build();
    }

    private LedgerEntryResponse mapToResponse(LedgerEntry entry) {
        return LedgerEntryResponse.builder()
                .id(entry.getId())
                .transactionId(entry.getTransactionId())
                .walletId(entry.getWalletId())
                .entryType(entry.getEntryType())
                .amount(entry.getAmount().setScale(2, ROUNDING))
                .currency(entry.getCurrency())
                .description(entry.getDescription())
                .timestamp(entry.getTimestamp())
                .build();
    }
}
