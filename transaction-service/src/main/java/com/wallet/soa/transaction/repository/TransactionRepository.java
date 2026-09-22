package com.wallet.soa.transaction.repository;

import com.wallet.soa.transaction.model.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, String> {
    List<Transaction> findBySourceWalletIdOrTargetWalletIdOrderByCreatedAtDesc(Long sourceWalletId, Long targetWalletId);
    List<Transaction> findBySourceUserIdOrTargetUserIdOrderByCreatedAtDesc(Long sourceUserId, Long targetUserId);
    boolean existsByIdempotencyKey(String idempotencyKey);
}
