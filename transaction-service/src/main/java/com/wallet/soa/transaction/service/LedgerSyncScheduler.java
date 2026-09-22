package com.wallet.soa.transaction.service;

import com.wallet.soa.transaction.client.LedgerClient;
import com.wallet.soa.transaction.dto.LedgerEntryDto;
import com.wallet.soa.transaction.model.PendingLedgerSync;
import com.wallet.soa.transaction.model.Transaction;
import com.wallet.soa.transaction.model.TransactionStatus;
import com.wallet.soa.transaction.repository.PendingLedgerSyncRepository;
import com.wallet.soa.transaction.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@EnableScheduling
@Slf4j
public class LedgerSyncScheduler {

    private final PendingLedgerSyncRepository pendingLedgerSyncRepository;
    private final TransactionRepository transactionRepository;
    private final LedgerClient ledgerClient;

    @Scheduled(fixedDelay = 15000)
    public void retryPendingLedgerSync() {
        List<PendingLedgerSync> pendingList = pendingLedgerSyncRepository.findByStatusOrderByCreatedAtAsc("PENDING");
        if (pendingList.isEmpty()) {
            return;
        }

        log.info("Found {} pending ledger synchronization records. Retrying...", pendingList.size());

        for (PendingLedgerSync item : pendingList) {
            try {
                LedgerEntryDto ledgerDto = LedgerEntryDto.builder()
                        .transactionId(item.getTransactionId())
                        .entries(List.of(
                                LedgerEntryDto.EntryItem.builder()
                                        .walletId(item.getSourceWalletId())
                                        .entryType("DEBIT")
                                        .amount(item.getAmount())
                                        .currency("INR")
                                        .description("Debit for transfer " + item.getTransactionId())
                                        .build(),
                                LedgerEntryDto.EntryItem.builder()
                                        .walletId(item.getTargetWalletId())
                                        .entryType("CREDIT")
                                        .amount(item.getAmount())
                                        .currency("INR")
                                        .description("Credit for transfer " + item.getTransactionId())
                                        .build()
                        ))
                        .build();

                ledgerClient.recordDoubleEntry(ledgerDto);

                item.setStatus("SYNCED");
                pendingLedgerSyncRepository.save(item);

                // Update Transaction status to COMPLETED
                transactionRepository.findById(item.getTransactionId()).ifPresent(tx -> {
                    tx.setStatus(TransactionStatus.COMPLETED);
                    transactionRepository.save(tx);
                });

                log.info("Successfully synchronized ledger for pending transaction {}", item.getTransactionId());

            } catch (Exception e) {
                item.setRetryCount(item.getRetryCount() + 1);
                item.setLastError(e.getMessage());
                if (item.getRetryCount() >= 10) {
                    item.setStatus("FAILED");
                }
                pendingLedgerSyncRepository.save(item);
                log.warn("Ledger synchronization retry failed for txn {}: {}", item.getTransactionId(), e.getMessage());
            }
        }
    }
}
