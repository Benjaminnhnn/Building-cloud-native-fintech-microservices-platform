package com.fintech.ledger.domain.port.out;

import com.fintech.ledger.domain.model.Journal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.Optional;
import java.util.UUID;

public interface JournalRepositoryPort {
    Journal save(Journal journal);
    Optional<Journal> findById(UUID id);
    Optional<Journal> findByReferenceId(String referenceId);
    Page<Journal> findAll(Pageable pageable);
}
