package com.fintech.ledger.adapter.out.persistence;

import com.fintech.ledger.adapter.out.persistence.repository.JournalJpaRepository;
import com.fintech.ledger.domain.model.Journal;
import com.fintech.ledger.domain.port.out.JournalRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class JournalRepositoryAdapter implements JournalRepositoryPort {
    private final JournalJpaRepository repository;

    @Override
    public Journal save(Journal journal) {
        return repository.save(journal);
    }

    @Override
    public Optional<Journal> findById(UUID id) {
        return repository.findById(id);
    }

    @Override
    public Optional<Journal> findByReferenceId(String referenceId) {
        return repository.findByReferenceId(referenceId);
    }

    @Override
    public Page<Journal> findAll(Pageable pageable) {
        return repository.findAll(pageable);
    }
}
