package com.fintech.ledger.domain.port.in;

import com.fintech.ledger.domain.model.AccountBalance;
import com.fintech.ledger.domain.model.Journal;
import com.fintech.ledger.domain.model.LedgerEntry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.UUID;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.Builder;
import lombok.Data;
import java.util.List;
import com.fintech.ledger.domain.model.EntryType;

public interface LedgerServicePort {
    Journal createJournal(CreateJournalCommand command);
    Journal getJournalById(UUID id);
    Journal getJournalByReferenceId(String referenceId);
    Page<LedgerEntry> getEntriesByAccountId(UUID accountId, Pageable pageable);
    AccountBalance getAccountBalance(UUID accountId);
    Page<Journal> listJournals(Pageable pageable);
    ReconciliationResult reconcile(UUID accountId);
    
    @Data
    @Builder
    class CreateJournalCommand {
        private String description;
        private String referenceId;
        private String referenceType;
        private String currency;
        private List<EntryItem> entries;
    }
    
    @Data
    @Builder
    class EntryItem {
        private UUID accountId;
        private EntryType entryType;
        private BigDecimal amount;
        private String description;
    }
    
    @Data
    @Builder
    class ReconciliationResult {
        private UUID accountId;
        private BigDecimal expectedBalance;
        private BigDecimal actualBalance;
        private boolean isBalanced;
        private BigDecimal discrepancy;
        private Instant checkedAt;
    }
}
