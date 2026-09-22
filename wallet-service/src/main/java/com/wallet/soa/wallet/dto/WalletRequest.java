package com.wallet.soa.wallet.dto;

import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WalletRequest {

    @NotNull(message = "User ID is required")
    private Long userId;

    private String currency; // default INR

    private BigDecimal initialDeposit;
}
