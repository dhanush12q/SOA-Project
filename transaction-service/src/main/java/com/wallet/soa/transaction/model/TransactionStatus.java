package com.wallet.soa.transaction.model;

public enum TransactionStatus {
    PENDING,
    COMPLETED,
    COMPLETED_PENDING_LEDGER_SYNC,
    FAILED,
    ROLLED_BACK
}
