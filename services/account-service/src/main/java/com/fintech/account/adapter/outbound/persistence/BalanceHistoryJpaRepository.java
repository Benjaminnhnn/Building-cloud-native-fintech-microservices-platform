package com.fintech.account.adapter.outbound.persistence;

import com.fintech.account.domain.model.BalanceHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface BalanceHistoryJpaRepository extends JpaRepository<BalanceHistory, UUID> {
    Page<BalanceHistory> findByAccountIdOrderByCreatedAtDesc(UUID accountId, Pageable pageable);
}
