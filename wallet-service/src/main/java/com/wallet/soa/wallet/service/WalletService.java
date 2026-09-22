package com.wallet.soa.wallet.service;

import com.wallet.soa.wallet.dto.*;
import com.wallet.soa.wallet.exception.InsufficientBalanceException;
import com.wallet.soa.wallet.model.TransactionType;
import com.wallet.soa.wallet.model.Wallet;
import com.wallet.soa.wallet.model.WalletStatus;
import com.wallet.soa.wallet.model.WalletTransaction;
import com.wallet.soa.wallet.repository.WalletRepository;
import com.wallet.soa.wallet.repository.WalletTransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class WalletService {

    private final WalletRepository walletRepository;
    private final WalletTransactionRepository transactionRepository;

    private static final int SCALE = 4;
    private static final RoundingMode ROUNDING = RoundingMode.HALF_EVEN;

    @Transactional
    public WalletResponse createWallet(WalletRequest request) {
        if (walletRepository.findByUserId(request.getUserId()).isPresent()) {
            throw new IllegalStateException("Wallet already exists for user ID: " + request.getUserId());
        }

        BigDecimal initialBalance = (request.getInitialDeposit() != null && request.getInitialDeposit().compareTo(BigDecimal.ZERO) > 0)
                ? request.getInitialDeposit().setScale(SCALE, ROUNDING)
                : BigDecimal.ZERO.setScale(SCALE, ROUNDING);

        Wallet wallet = Wallet.builder()
                .userId(request.getUserId())
                .balance(initialBalance)
                .currency(request.getCurrency() != null ? request.getCurrency() : "INR")
                .status(WalletStatus.ACTIVE)
                .build();

        Wallet saved = walletRepository.save(wallet);

        if (initialBalance.compareTo(BigDecimal.ZERO) > 0) {
            recordTransaction(saved.getId(), TransactionType.DEPOSIT, initialBalance, saved.getBalance(), "INITIAL_DEPOSIT", "Initial wallet creation deposit");
        }

        return mapToResponse(saved);
    }

    public WalletResponse getWalletById(Long walletId) {
        Wallet wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new IllegalArgumentException("Wallet not found with ID: " + walletId));
        return mapToResponse(wallet);
    }

    @Transactional
    public WalletResponse getWalletByUserId(Long userId) {
        // Auto-create wallet if it doesn't exist (covers admin and new users)
        return walletRepository.findByUserId(userId)
                .map(this::mapToResponse)
                .orElseGet(() -> {
                    log.info("No wallet found for user ID {}. Auto-creating with zero balance...", userId);
                    return createWallet(WalletRequest.builder()
                            .userId(userId)
                            .currency("INR")
                            .initialDeposit(BigDecimal.ZERO)
                            .build());
                });
    }

    public BalanceResponse getBalance(Long walletId) {
        Wallet wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new IllegalArgumentException("Wallet not found with ID: " + walletId));
        return BalanceResponse.builder()
                .walletId(wallet.getId())
                .userId(wallet.getUserId())
                .balance(wallet.getBalance().setScale(2, ROUNDING))
                .currency(wallet.getCurrency())
                .build();
    }

    public List<WalletResponse> getAllWallets() {
        return walletRepository.findAll().stream().map(this::mapToResponse).toList();
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public WalletResponse deposit(Long walletId, DepositRequest request) {
        if (request.getAmount() == null || request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Deposit amount must be strictly greater than 0");
        }

        Wallet wallet = walletRepository.findByIdWithPessimisticLock(walletId)
                .orElseThrow(() -> new IllegalArgumentException("Wallet not found with ID: " + walletId));

        if (wallet.getStatus() != WalletStatus.ACTIVE) {
            throw new IllegalStateException("Cannot deposit into non-active wallet (Status: " + wallet.getStatus() + ")");
        }

        BigDecimal depositAmount = request.getAmount().setScale(SCALE, ROUNDING);
        wallet.setBalance(wallet.getBalance().add(depositAmount));
        Wallet updated = walletRepository.save(wallet);

        recordTransaction(wallet.getId(), TransactionType.DEPOSIT, depositAmount, updated.getBalance(), request.getReferenceId(), request.getDescription());
        log.info("Deposited {} to wallet {}. New balance: {}", depositAmount, walletId, updated.getBalance());

        return mapToResponse(updated);
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public WalletResponse withdraw(Long walletId, WithdrawRequest request) {
        if (request.getAmount() == null || request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Withdrawal amount must be strictly greater than 0");
        }

        Wallet wallet = walletRepository.findByIdWithPessimisticLock(walletId)
                .orElseThrow(() -> new IllegalArgumentException("Wallet not found with ID: " + walletId));

        if (wallet.getStatus() != WalletStatus.ACTIVE) {
            throw new IllegalStateException("Cannot withdraw from non-active wallet (Status: " + wallet.getStatus() + ")");
        }

        BigDecimal withdrawAmount = request.getAmount().setScale(SCALE, ROUNDING);

        if (wallet.getBalance().compareTo(withdrawAmount) < 0) {
            throw new InsufficientBalanceException("Insufficient funds. Current balance: " + wallet.getBalance().setScale(2, ROUNDING) + ", Requested: " + withdrawAmount.setScale(2, ROUNDING));
        }

        wallet.setBalance(wallet.getBalance().subtract(withdrawAmount));
        Wallet updated = walletRepository.save(wallet);

        recordTransaction(wallet.getId(), TransactionType.WITHDRAWAL, withdrawAmount, updated.getBalance(), request.getReferenceId(), request.getDescription());
        log.info("Withdrew {} from wallet {}. New balance: {}", withdrawAmount, walletId, updated.getBalance());

        return mapToResponse(updated);
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public WalletResponse debit(Long walletId, DebitCreditRequest request) {
        BigDecimal amount = request.getAmount().setScale(SCALE, ROUNDING);

        Wallet wallet = walletRepository.findByIdWithPessimisticLock(walletId)
                .orElseThrow(() -> new IllegalArgumentException("Wallet not found with ID: " + walletId));

        if (wallet.getStatus() != WalletStatus.ACTIVE) {
            throw new IllegalStateException("Wallet is not active (Status: " + wallet.getStatus() + ")");
        }

        if (wallet.getBalance().compareTo(amount) < 0) {
            throw new InsufficientBalanceException("Insufficient funds. Available: " + wallet.getBalance().setScale(2, ROUNDING) + ", Required: " + amount.setScale(2, ROUNDING));
        }

        wallet.setBalance(wallet.getBalance().subtract(amount));
        Wallet updated = walletRepository.save(wallet);

        recordTransaction(wallet.getId(), TransactionType.TRANSFER_DEBIT, amount, updated.getBalance(), request.getTransactionId(), request.getDescription());
        return mapToResponse(updated);
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public WalletResponse credit(Long walletId, DebitCreditRequest request) {
        BigDecimal amount = request.getAmount().setScale(SCALE, ROUNDING);

        Wallet wallet = walletRepository.findByIdWithPessimisticLock(walletId)
                .orElseThrow(() -> new IllegalArgumentException("Wallet not found with ID: " + walletId));

        if (wallet.getStatus() != WalletStatus.ACTIVE) {
            throw new IllegalStateException("Wallet is not active (Status: " + wallet.getStatus() + ")");
        }

        wallet.setBalance(wallet.getBalance().add(amount));
        Wallet updated = walletRepository.save(wallet);

        recordTransaction(wallet.getId(), TransactionType.TRANSFER_CREDIT, amount, updated.getBalance(), request.getTransactionId(), request.getDescription());
        return mapToResponse(updated);
    }

    public List<WalletTransaction> getTransactionHistory(Long walletId) {
        return transactionRepository.findByWalletIdOrderByTimestampDesc(walletId);
    }

    private void recordTransaction(Long walletId, TransactionType type, BigDecimal amount, BigDecimal balanceAfter, String ref, String desc) {
        WalletTransaction tx = WalletTransaction.builder()
                .walletId(walletId)
                .type(type)
                .amount(amount)
                .balanceAfter(balanceAfter)
                .referenceId(ref)
                .description(desc)
                .build();
        transactionRepository.save(tx);
    }

    public WalletResponse mapToResponse(Wallet wallet) {
        return WalletResponse.builder()
                .id(wallet.getId())
                .userId(wallet.getUserId())
                .balance(wallet.getBalance().setScale(2, ROUNDING))
                .currency(wallet.getCurrency())
                .status(wallet.getStatus())
                .createdAt(wallet.getCreatedAt())
                .updatedAt(wallet.getUpdatedAt())
                .build();
    }
}
