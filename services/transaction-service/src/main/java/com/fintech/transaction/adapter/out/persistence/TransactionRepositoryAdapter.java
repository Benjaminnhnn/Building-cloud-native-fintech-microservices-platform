package com.fintech.transaction.adapter.out.persistence;

import com.fintech.transaction.domain.model.Transaction;
import com.fintech.transaction.port.out.TransactionRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class TransactionRepositoryAdapter implements TransactionRepositoryPort {

    private final TransactionJpaRepository repository;

    @Override
    public Transaction save(Transaction transaction) {
        return repository.save(transaction);
    }

    @Override
    public Optional<Transaction> findById(UUID id) {
        return repository.findById(id);
    }

    @Override
    public Optional<Transaction> findByReferenceId(String referenceId) {
        return repository.findByReferenceId(referenceId);
    }

    @Override
    public Optional<Transaction> findByIdempotencyKey(String idempotencyKey) {
        return repository.findByIdempotencyKey(idempotencyKey);
    }

    @Override
    public Page<Transaction> findBySourceAccountIdOrDestinationAccountId(UUID sourceId, UUID destId, Pageable pageable) {
        return repository.findBySourceAccountIdOrDestinationAccountIdOrderByCreatedAtDesc(sourceId, destId, pageable);
    }

    @Override
    public Page<Transaction> findAll(Pageable pageable) {
        return repository.findAll(pageable);
    }

    @Override
    public boolean existsByIdempotencyKey(String idempotencyKey) {
        return repository.existsByIdempotencyKey(idempotencyKey);
    }
}
