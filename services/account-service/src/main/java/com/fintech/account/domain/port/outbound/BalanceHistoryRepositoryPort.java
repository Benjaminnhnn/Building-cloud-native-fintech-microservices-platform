package com.fintech.account.domain.port.outbound;

import com.fintech.account.domain.model.BalanceHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface BalanceHistoryRepositoryPort {
    BalanceHistory save(BalanceHistory balanceHistory);
    Page<BalanceHistory> findByAccountId(UUID accountId, Pageable pageable);
}
