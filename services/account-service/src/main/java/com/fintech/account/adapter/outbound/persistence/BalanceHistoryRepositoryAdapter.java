package com.fintech.account.adapter.outbound.persistence;

import com.fintech.account.domain.model.BalanceHistory;
import com.fintech.account.domain.port.outbound.BalanceHistoryRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class BalanceHistoryRepositoryAdapter implements BalanceHistoryRepositoryPort {

    private final BalanceHistoryJpaRepository jpaRepository;

    @Override
    public BalanceHistory save(BalanceHistory balanceHistory) {
        return jpaRepository.save(balanceHistory);
    }

    @Override
    public Page<BalanceHistory> findByAccountId(UUID accountId, Pageable pageable) {
        return jpaRepository.findByAccountIdOrderByCreatedAtDesc(accountId, pageable);
    }
}
