package com.wallet.soa.transaction.repository;

import com.wallet.soa.transaction.model.PendingLedgerSync;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PendingLedgerSyncRepository extends JpaRepository<PendingLedgerSync, Long> {
    List<PendingLedgerSync> findByStatusOrderByCreatedAtAsc(String status);
}
