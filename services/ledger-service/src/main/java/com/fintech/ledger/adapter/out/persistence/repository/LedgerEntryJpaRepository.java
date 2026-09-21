package com.fintech.ledger.adapter.out.persistence.repository;

import com.fintech.ledger.domain.model.LedgerEntry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.math.BigDecimal;
import java.util.UUID;

public interface LedgerEntryJpaRepository extends JpaRepository<LedgerEntry, UUID> {
    Page<LedgerEntry> findByAccountId(UUID accountId, Pageable pageable);
    
    @Query("SELECT SUM(e.amount) FROM LedgerEntry e WHERE e.accountId = :accountId AND e.entryType = :entryType")
    BigDecimal sumAmountByAccountIdAndEntryType(UUID accountId, String entryType);
}
