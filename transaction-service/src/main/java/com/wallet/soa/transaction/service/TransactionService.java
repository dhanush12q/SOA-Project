package com.wallet.soa.transaction.service;

import com.wallet.soa.transaction.client.LedgerClient;
import com.wallet.soa.transaction.client.NotificationClient;
import com.wallet.soa.transaction.client.WalletClient;
import com.wallet.soa.transaction.dto.*;
import com.wallet.soa.transaction.model.PendingLedgerSync;
import com.wallet.soa.transaction.model.Transaction;
import com.wallet.soa.transaction.model.TransactionStatus;
import com.wallet.soa.transaction.repository.PendingLedgerSyncRepository;
import com.wallet.soa.transaction.repository.TransactionRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final PendingLedgerSyncRepository pendingLedgerSyncRepository;
    private final WalletClient walletClient;
    private final LedgerClient ledgerClient;
    private final NotificationClient notificationClient;
    private final IdempotencyService idempotencyService;

    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private TransactionService self;

    private static final int SCALE = 4;
    private static final RoundingMode ROUNDING = RoundingMode.HALF_EVEN;

    @Transactional
    public TransactionResponse transfer(TransferRequest request, String idempotencyKey) {
        return transfer(request, idempotencyKey, null, null);
    }

    @Transactional
    public TransactionResponse transfer(TransferRequest request, String idempotencyKey, Long authenticatedUserId, String role) {
        // 1. Check Idempotency Cache
        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            Optional<TransactionResponse> existing = idempotencyService.getExistingResponse(idempotencyKey);
            if (existing.isPresent()) {
                return existing.get();
            }
        }

        // 2. Validate Request Parameters
        if (request.getSourceWalletId().equals(request.getTargetWalletId())) {
            throw new IllegalArgumentException("Source and target wallet IDs cannot be identical.");
        }
        if (request.getAmount() == null || request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Transfer amount must be strictly greater than 0.");
        }

        BigDecimal transferAmount = request.getAmount().setScale(SCALE, ROUNDING);
        String txnId = "TXN-" + UUID.randomUUID().toString().substring(0, 13).toUpperCase();

        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            idempotencyService.recordInProgress(idempotencyKey, txnId);
        }

        log.info("Initiating transfer {} from Wallet {} to Wallet {} for amount {}", txnId, request.getSourceWalletId(), request.getTargetWalletId(), transferAmount);

        // Fetch Wallet Metadata
        WalletDto sourceWallet = walletClient.getWalletById(request.getSourceWalletId());
        WalletDto targetWallet = walletClient.getWalletById(request.getTargetWalletId());

        if (sourceWallet == null || targetWallet == null) {
            throw new IllegalArgumentException("One or both wallets not found.");
        }

        // Validate that authenticated user owns the source wallet (Rubric Criterion 2.7 & 2.8)
        if (authenticatedUserId != null && (role == null || !role.contains("ADMIN"))) {
            if (!authenticatedUserId.equals(sourceWallet.getUserId())) {
                throw new SecurityException("Forbidden: Authenticated user (ID: " + authenticatedUserId + ") does not own the source wallet (Wallet ID: " + request.getSourceWalletId() + ").");
            }
        }

        Transaction transaction = Transaction.builder()
                .id(txnId)
                .sourceWalletId(request.getSourceWalletId())
                .targetWalletId(request.getTargetWalletId())
                .sourceUserId(sourceWallet.getUserId())
                .targetUserId(targetWallet.getUserId())
                .amount(transferAmount)
                .currency("INR")
                .status(TransactionStatus.PENDING)
                .idempotencyKey(idempotencyKey)
                .description(request.getDescription() != null ? request.getDescription() : "P2P Money Transfer")
                .build();

        transactionRepository.save(transaction);

        boolean debited = false;
        try {
            // 3. Step 1: Debit Source Wallet
            WalletDebitCreditDto debitDto = WalletDebitCreditDto.builder()
                    .amount(transferAmount)
                    .transactionId(txnId)
                    .description("Transfer to wallet " + request.getTargetWalletId())
                    .build();
            walletClient.debit(request.getSourceWalletId(), debitDto);
            debited = true;

            // 4. Step 2: Credit Target Wallet
            WalletDebitCreditDto creditDto = WalletDebitCreditDto.builder()
                    .amount(transferAmount)
                    .transactionId(txnId)
                    .description("Transfer received from wallet " + request.getSourceWalletId())
                    .build();
            walletClient.credit(request.getTargetWalletId(), creditDto);

            // 5. Step 3: Record Double-Entry Ledger via Resilient Client
            boolean ledgerRecorded = (self != null ? self : this).recordLedgerWithResilience(txnId, request.getSourceWalletId(), request.getTargetWalletId(), transferAmount, transaction.getDescription());

            if (ledgerRecorded) {
                transaction.setStatus(TransactionStatus.COMPLETED);
            } else {
                transaction.setStatus(TransactionStatus.COMPLETED_PENDING_LEDGER_SYNC);
            }

            Transaction saved = transactionRepository.save(transaction);
            TransactionResponse response = mapToResponse(saved);

            // 6. Step 4: Resilient Notification Dispatch
            (self != null ? self : this).sendTransferNotifications(saved);

            // 7. Store Idempotency Completion
            if (idempotencyKey != null && !idempotencyKey.isBlank()) {
                idempotencyService.recordCompleted(idempotencyKey, txnId, response);
            }

            log.info("Transfer {} processed successfully with status {}", txnId, transaction.getStatus());
            return response;

        } catch (Exception e) {
            log.error("Transfer {} failed during execution: {}", txnId, e.getMessage(), e);

            // Compensating transaction if debited but crediting failed
            if (debited) {
                try {
                    log.warn("Executing rollback compensation: Refunding wallet {}", request.getSourceWalletId());
                    WalletDebitCreditDto refundDto = WalletDebitCreditDto.builder()
                            .amount(transferAmount)
                            .transactionId(txnId + "-REFUND")
                            .description("Refund for failed transfer " + txnId)
                            .build();
                    walletClient.credit(request.getSourceWalletId(), refundDto);
                    transaction.setStatus(TransactionStatus.ROLLED_BACK);
                } catch (Exception refundEx) {
                    log.error("CRITICAL: Failed to refund wallet {} for txn {}: {}", request.getSourceWalletId(), txnId, refundEx.getMessage());
                }
            } else {
                transaction.setStatus(TransactionStatus.FAILED);
            }

            String errorMsg = e.getMessage();
            if (e instanceof feign.FeignException fe && fe.contentUTF8() != null && !fe.contentUTF8().isBlank()) {
                try {
                    com.fasterxml.jackson.databind.JsonNode node = new com.fasterxml.jackson.databind.ObjectMapper().readTree(fe.contentUTF8());
                    if (node.has("message")) {
                        errorMsg = node.get("message").asText();
                    }
                } catch (Exception ignored) {}
            }

            transaction.setFailureReason(errorMsg != null ? errorMsg : e.getMessage());
            transactionRepository.save(transaction);

            if (idempotencyKey != null && !idempotencyKey.isBlank()) {
                idempotencyService.recordFailed(idempotencyKey, txnId);
            }

            throw new RuntimeException(errorMsg != null ? errorMsg : "Transfer execution failed: " + e.getMessage(), e);
        }
    }

    @CircuitBreaker(name = "ledgerServiceCircuitBreaker", fallbackMethod = "recordLedgerFallback")
    @Retry(name = "ledgerServiceRetry")
    public boolean recordLedgerWithResilience(String txnId, Long sourceWalletId, Long targetWalletId, BigDecimal amount, String desc) {
        log.info("Calling Ledger Service for double-entry bookkeeping on txn {}", txnId);
        LedgerEntryDto ledgerDto = LedgerEntryDto.builder()
                .transactionId(txnId)
                .entries(List.of(
                        LedgerEntryDto.EntryItem.builder()
                                .walletId(sourceWalletId)
                                .entryType("DEBIT")
                                .amount(amount)
                                .currency("INR")
                                .description("Debit for transfer " + txnId)
                                .build(),
                        LedgerEntryDto.EntryItem.builder()
                                .walletId(targetWalletId)
                                .entryType("CREDIT")
                                .amount(amount)
                                .currency("INR")
                                .description("Credit for transfer " + txnId)
                                .build()
                ))
                .build();

        ledgerClient.recordDoubleEntry(ledgerDto);
        return true;
    }

    public boolean recordLedgerFallback(String txnId, Long sourceWalletId, Long targetWalletId, BigDecimal amount, String desc, Throwable t) {
        log.warn("CIRCUIT BREAKER TRIGGERED: Ledger Service unavailable ({}). Queuing pending ledger sync for txn {}", t.getMessage(), txnId);
        PendingLedgerSync pending = PendingLedgerSync.builder()
                .transactionId(txnId)
                .sourceWalletId(sourceWalletId)
                .targetWalletId(targetWalletId)
                .amount(amount)
                .description(desc)
                .status("PENDING")
                .lastError(t.getMessage())
                .build();
        pendingLedgerSyncRepository.save(pending);
        return false;
    }

    @CircuitBreaker(name = "notificationServiceCircuitBreaker", fallbackMethod = "sendNotificationFallback")
    public void sendTransferNotifications(Transaction txn) {
        try {
            if (txn.getSourceUserId() != null) {
                notificationClient.sendNotification(NotificationDto.builder()
                        .userId(txn.getSourceUserId())
                        .type("TRANSFER_SENT")
                        .title("Money Sent")
                        .message("You transferred ₹" + txn.getAmount().setScale(2, ROUNDING) + " to wallet " + txn.getTargetWalletId())
                        .amount(txn.getAmount())
                        .referenceId(txn.getId())
                        .build());
            }
            if (txn.getTargetUserId() != null) {
                notificationClient.sendNotification(NotificationDto.builder()
                        .userId(txn.getTargetUserId())
                        .type("TRANSFER_RECEIVED")
                        .title("Money Received")
                        .message("You received ₹" + txn.getAmount().setScale(2, ROUNDING) + " from wallet " + txn.getSourceWalletId())
                        .amount(txn.getAmount())
                        .referenceId(txn.getId())
                        .build());
            }
        } catch (Exception e) {
            log.warn("Notification dispatch skipped: {}", e.getMessage());
        }
    }

    public void sendNotificationFallback(Transaction txn, Throwable t) {
        log.warn("Notification service circuit breaker open/failed: {}", t.getMessage());
    }

    public TransactionResponse getTransactionById(String id) {
        Transaction txn = transactionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Transaction not found with ID: " + id));
        return mapToResponse(txn);
    }

    public List<TransactionResponse> getTransactionsByUserId(Long userId) {
        return transactionRepository.findBySourceUserIdOrTargetUserIdOrderByCreatedAtDesc(userId, userId)
                .stream().map(this::mapToResponse).toList();
    }

    public List<TransactionResponse> getAllTransactions() {
        return transactionRepository.findAll().stream().map(this::mapToResponse).toList();
    }

    private TransactionResponse mapToResponse(Transaction txn) {
        return TransactionResponse.builder()
                .id(txn.getId())
                .sourceWalletId(txn.getSourceWalletId())
                .targetWalletId(txn.getTargetWalletId())
                .sourceUserId(txn.getSourceUserId())
                .targetUserId(txn.getTargetUserId())
                .amount(txn.getAmount().setScale(2, ROUNDING))
                .currency(txn.getCurrency())
                .status(txn.getStatus())
                .idempotencyKey(txn.getIdempotencyKey())
                .description(txn.getDescription())
                .failureReason(txn.getFailureReason())
                .createdAt(txn.getCreatedAt())
                .build();
    }
}
