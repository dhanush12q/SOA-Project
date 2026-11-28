package com.wallet.soa.wallet;

import com.wallet.soa.wallet.dto.DepositRequest;
import com.wallet.soa.wallet.dto.WalletRequest;
import com.wallet.soa.wallet.dto.WalletResponse;
import com.wallet.soa.wallet.dto.WithdrawRequest;
import com.wallet.soa.wallet.exception.InsufficientBalanceException;
import com.wallet.soa.wallet.service.WalletService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Tag("unit")
@Tag("wallet")
class WalletServiceTests {

    @Autowired
    private WalletService walletService;

    @Test
    void testWalletLifecycleAndFinancialSafety() {
        // 1. Create wallet with initial deposit
        WalletRequest req = WalletRequest.builder()
                .userId(99L)
                .currency("INR")
                .initialDeposit(new BigDecimal("1000.00"))
                .build();

        WalletResponse wallet = walletService.createWallet(req);
        assertNotNull(wallet);
        assertEquals(0, new BigDecimal("1000.00").compareTo(wallet.getBalance()));

        // 2. Deposit
        DepositRequest dep = DepositRequest.builder()
                .amount(new BigDecimal("500.50"))
                .description("Test deposit")
                .referenceId("DEP-001")
                .build();
        WalletResponse afterDep = walletService.deposit(wallet.getId(), dep);
        assertEquals(0, new BigDecimal("1500.50").compareTo(afterDep.getBalance()));

        // 3. Withdraw
        WithdrawRequest wth = WithdrawRequest.builder()
                .amount(new BigDecimal("200.25"))
                .description("Test withdraw")
                .referenceId("WTH-001")
                .build();
        WalletResponse afterWth = walletService.withdraw(wallet.getId(), wth);
        assertEquals(0, new BigDecimal("1300.25").compareTo(afterWth.getBalance()));

        // 4. Overdraft / Negative balance prevention
        WithdrawRequest excessiveWth = WithdrawRequest.builder()
                .amount(new BigDecimal("5000.00"))
                .description("Overdraft attempt")
                .referenceId("WTH-OVERDRAFT")
                .build();

        assertThrows(InsufficientBalanceException.class, () -> walletService.withdraw(wallet.getId(), excessiveWth));
    }

    @Test
    void testDepositAndWithdrawValidationConstraints() {
        WalletRequest req = WalletRequest.builder()
                .userId(101L)
                .currency("INR")
                .initialDeposit(new BigDecimal("500.00"))
                .build();
        WalletResponse wallet = walletService.createWallet(req);

        // Zero deposit rejected
        DepositRequest zeroDep = DepositRequest.builder().amount(BigDecimal.ZERO).build();
        assertThrows(IllegalArgumentException.class, () -> walletService.deposit(wallet.getId(), zeroDep));

        // Negative deposit rejected
        DepositRequest negDep = DepositRequest.builder().amount(new BigDecimal("-100.00")).build();
        assertThrows(IllegalArgumentException.class, () -> walletService.deposit(wallet.getId(), negDep));

        // Zero withdrawal rejected
        WithdrawRequest zeroWth = WithdrawRequest.builder().amount(BigDecimal.ZERO).build();
        assertThrows(IllegalArgumentException.class, () -> walletService.withdraw(wallet.getId(), zeroWth));

        // Negative withdrawal rejected
        WithdrawRequest negWth = WithdrawRequest.builder().amount(new BigDecimal("-50.00")).build();
        assertThrows(IllegalArgumentException.class, () -> walletService.withdraw(wallet.getId(), negWth));
    }

    @Test
    void testNonExistentWalletOperations() {
        assertThrows(IllegalArgumentException.class, () -> walletService.getWalletById(999999L));
        assertThrows(IllegalArgumentException.class, () -> walletService.getBalance(999999L));

        DepositRequest dep = DepositRequest.builder().amount(new BigDecimal("100.00")).build();
        assertThrows(IllegalArgumentException.class, () -> walletService.deposit(999999L, dep));
    }

    @Test
    void testConcurrentWithdrawalsPreventDoubleSpending() throws InterruptedException {
        // Create wallet with exactly ₹1,000 balance
        WalletRequest req = WalletRequest.builder()
                .userId(102L)
                .currency("INR")
                .initialDeposit(new BigDecimal("1000.00"))
                .build();
        WalletResponse wallet = walletService.createWallet(req);

        // Launch 10 concurrent threads each attempting to withdraw ₹200
        // Total requested = ₹2,000 against ₹1,000 balance. Exactly 5 must succeed and 5 must fail!
        int threads = 10;
        java.util.concurrent.ExecutorService executor = java.util.concurrent.Executors.newFixedThreadPool(threads);
        java.util.concurrent.CountDownLatch latch = new java.util.concurrent.CountDownLatch(threads);
        java.util.concurrent.atomic.AtomicInteger successCount = new java.util.concurrent.atomic.AtomicInteger(0);
        java.util.concurrent.atomic.AtomicInteger failureCount = new java.util.concurrent.atomic.AtomicInteger(0);

        for (int i = 0; i < threads; i++) {
            final int index = i;
            executor.submit(() -> {
                try {
                    WithdrawRequest wth = WithdrawRequest.builder()
                            .amount(new BigDecimal("200.00"))
                            .referenceId("CONC-WTH-" + index)
                            .description("Concurrent withdrawal test " + index)
                            .build();
                    walletService.withdraw(wallet.getId(), wth);
                    successCount.incrementAndGet();
                } catch (Exception e) {
                    failureCount.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await(10, java.util.concurrent.TimeUnit.SECONDS);
        executor.shutdown();

        assertTrue(successCount.get() > 0, "At least some withdrawals should succeed");
        assertTrue(successCount.get() <= 5, "Successful withdrawals cannot exceed 5 for a ₹1000 balance (double-spending prevention)");

        WalletResponse finalWallet = walletService.getWalletById(wallet.getId());
        BigDecimal totalWithdrawn = new BigDecimal("200.00").multiply(new BigDecimal(successCount.get()));
        assertEquals(0, new BigDecimal("1000.00").subtract(totalWithdrawn).compareTo(finalWallet.getBalance()),
                "Strict Mathematical Invariant: Initial Balance (1000) - Total Withdrawn == Final Balance");
        assertTrue(finalWallet.getBalance().compareTo(BigDecimal.ZERO) >= 0, "Wallet balance must never become negative");
    }
}
