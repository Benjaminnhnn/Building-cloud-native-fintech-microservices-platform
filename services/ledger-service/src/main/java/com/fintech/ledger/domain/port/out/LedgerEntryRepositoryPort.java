package com.fintech.ledger.domain.port.out;

import com.fintech.ledger.domain.model.LedgerEntry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.UUID;
import java.math.BigDecimal;

public interface LedgerEntryRepositoryPort {
    Page<LedgerEntry> findByAccountId(UUID accountId, Pageable pageable);
    BigDecimal sumAmountByAccountIdAndEntryType(UUID accountId, String entryType);
}
