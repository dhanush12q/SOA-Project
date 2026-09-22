package com.wallet.soa.ledger.dto;

import com.wallet.soa.ledger.model.EntryType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LedgerBatchRequest {

    @NotBlank(message = "Transaction ID is required")
    private String transactionId;

    @NotEmpty(message = "Ledger batch must contain entries")
    @Valid
    private List<LedgerItemRequest> entries;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class LedgerItemRequest {
        @NotNull(message = "Wallet ID is required")
        private Long walletId;

        @NotNull(message = "Entry type (DEBIT or CREDIT) is required")
        private EntryType entryType;

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be strictly greater than 0")
        private BigDecimal amount;

        private String currency;

        private String description;
    }
}
