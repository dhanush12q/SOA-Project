package com.wallet.soa.wallet.dto;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BalanceResponse {
    private Long walletId;
    private Long userId;
    private BigDecimal balance;
    private String currency;
}
