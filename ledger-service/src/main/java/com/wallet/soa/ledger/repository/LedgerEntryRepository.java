package com.wallet.soa.ledger.repository;

import com.wallet.soa.ledger.model.LedgerEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, Long> {

    List<LedgerEntry> findByTransactionIdOrderByTimestampAsc(String transactionId);

    List<LedgerEntry> findByWalletIdOrderByTimestampDesc(Long walletId);

    boolean existsByTransactionId(String transactionId);

    @Query("SELECT COALESCE(SUM(l.amount), 0) FROM LedgerEntry l WHERE l.transactionId = :transactionId AND l.entryType = 'DEBIT'")
    BigDecimal calculateTotalDebitByTransaction(@Param("transactionId") String transactionId);

    @Query("SELECT COALESCE(SUM(l.amount), 0) FROM LedgerEntry l WHERE l.transactionId = :transactionId AND l.entryType = 'CREDIT'")
    BigDecimal calculateTotalCreditByTransaction(@Param("transactionId") String transactionId);

    @Query("SELECT COALESCE(SUM(l.amount), 0) FROM LedgerEntry l WHERE l.walletId = :walletId AND l.entryType = 'DEBIT'")
    BigDecimal calculateTotalDebitByWallet(@Param("walletId") Long walletId);

    @Query("SELECT COALESCE(SUM(l.amount), 0) FROM LedgerEntry l WHERE l.walletId = :walletId AND l.entryType = 'CREDIT'")
    BigDecimal calculateTotalCreditByWallet(@Param("walletId") Long walletId);
}
