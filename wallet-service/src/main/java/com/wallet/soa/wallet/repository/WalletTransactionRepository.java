package com.wallet.soa.wallet.repository;

import com.wallet.soa.wallet.model.WalletTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface WalletTransactionRepository extends JpaRepository<WalletTransaction, Long> {
    List<WalletTransaction> findByWalletIdOrderByTimestampDesc(Long walletId);
    boolean existsByReferenceId(String referenceId);
}
