package com.fintech.ledger.adapter.out.persistence.repository;

import com.fintech.ledger.domain.model.Journal;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface JournalJpaRepository extends JpaRepository<Journal, UUID> {
    Optional<Journal> findByReferenceId(String referenceId);
}
