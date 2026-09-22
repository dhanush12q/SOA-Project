package com.wallet.soa.transaction.client;

import com.wallet.soa.transaction.dto.LedgerEntryDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Map;

@FeignClient(name = "ledger-service")
public interface LedgerClient {

    @PostMapping("/api/ledger/entries")
    Object recordDoubleEntry(@RequestBody LedgerEntryDto request);
}
