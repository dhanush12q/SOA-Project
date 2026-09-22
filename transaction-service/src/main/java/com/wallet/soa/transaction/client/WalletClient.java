package com.wallet.soa.transaction.client;

import com.wallet.soa.transaction.dto.WalletDebitCreditDto;
import com.wallet.soa.transaction.dto.WalletDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "wallet-service")
public interface WalletClient {

    @GetMapping("/api/wallets/{walletId}")
    WalletDto getWalletById(@PathVariable("walletId") Long walletId);

    @PostMapping("/api/wallets/{walletId}/debit")
    WalletDto debit(@PathVariable("walletId") Long walletId, @RequestBody WalletDebitCreditDto request);

    @PostMapping("/api/wallets/{walletId}/credit")
    WalletDto credit(@PathVariable("walletId") Long walletId, @RequestBody WalletDebitCreditDto request);
}
