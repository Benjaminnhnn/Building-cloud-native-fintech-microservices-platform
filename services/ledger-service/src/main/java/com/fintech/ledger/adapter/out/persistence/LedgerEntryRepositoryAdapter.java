package com.fintech.ledger.adapter.out.persistence;

import com.fintech.ledger.adapter.out.persistence.repository.LedgerEntryJpaRepository;
import com.fintech.ledger.domain.model.LedgerEntry;
import com.fintech.ledger.domain.port.out.LedgerEntryRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;
import com.fintech.ledger.domain.model.EntryType;

@Component
@RequiredArgsConstructor
public class LedgerEntryRepositoryAdapter implements LedgerEntryRepositoryPort {
    private final LedgerEntryJpaRepository repository;

    @Override
    public Page<LedgerEntry> findByAccountId(UUID accountId, Pageable pageable) {
        return repository.findByAccountId(accountId, pageable);
    }

    @Override
    public BigDecimal sumAmountByAccountIdAndEntryType(UUID accountId, String entryType) {
        return repository.sumAmountByAccountIdAndEntryType(accountId, entryType);
    }
}
