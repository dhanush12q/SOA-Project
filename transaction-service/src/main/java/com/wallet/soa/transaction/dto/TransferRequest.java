package com.wallet.soa.transaction.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TransferRequest {

    @NotNull(message = "Source wallet ID is required")
    private Long sourceWalletId;

    @NotNull(message = "Target wallet ID is required")
    private Long targetWalletId;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Transfer amount must be strictly greater than 0")
    private BigDecimal amount;

    private String description;
}
