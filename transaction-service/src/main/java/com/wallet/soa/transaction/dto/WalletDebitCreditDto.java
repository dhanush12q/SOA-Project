package com.wallet.soa.transaction.dto;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WalletDebitCreditDto {
    private BigDecimal amount;
    private String transactionId;
    private String description;
}
