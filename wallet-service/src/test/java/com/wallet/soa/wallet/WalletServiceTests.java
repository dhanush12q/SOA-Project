package com.wallet.soa.wallet;

import com.wallet.soa.wallet.dto.DepositRequest;
import com.wallet.soa.wallet.dto.WalletRequest;
import com.wallet.soa.wallet.dto.WalletResponse;
import com.wallet.soa.wallet.dto.WithdrawRequest;
import com.wallet.soa.wallet.exception.InsufficientBalanceException;
import com.wallet.soa.wallet.service.WalletService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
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
}
