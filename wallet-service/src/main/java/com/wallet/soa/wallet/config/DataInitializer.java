package com.wallet.soa.wallet.config;

import com.wallet.soa.wallet.dto.WalletRequest;
import com.wallet.soa.wallet.repository.WalletRepository;
import com.wallet.soa.wallet.service.WalletService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final WalletRepository walletRepository;
    private final WalletService walletService;

    @Override
    public void run(String... args) {
        if (walletRepository.count() == 0) {
            log.info("Initializing Seed Wallets (Alice: ₹10,000, Bob: ₹5,000)...");

            // Wallet A for User 2 (Alice) with ₹10,000
            walletService.createWallet(WalletRequest.builder()
                    .userId(2L)
                    .currency("INR")
                    .initialDeposit(new BigDecimal("10000.00"))
                    .build());

            // Wallet B for User 3 (Bob) with ₹5,000
            walletService.createWallet(WalletRequest.builder()
                    .userId(3L)
                    .currency("INR")
                    .initialDeposit(new BigDecimal("5000.00"))
                    .build());

            log.info("Seed wallets created successfully.");
        }
    }
}
