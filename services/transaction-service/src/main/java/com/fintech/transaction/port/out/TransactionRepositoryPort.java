package com.fintech.transaction.port.out;

import com.fintech.transaction.domain.model.Transaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;
import java.util.UUID;

public interface TransactionRepositoryPort {
    Transaction save(Transaction transaction);
    Optional<Transaction> findById(UUID id);
    Optional<Transaction> findByReferenceId(String referenceId);
    Optional<Transaction> findByIdempotencyKey(String idempotencyKey);
    Page<Transaction> findBySourceAccountIdOrDestinationAccountId(UUID sourceId, UUID destId, Pageable pageable);
    Page<Transaction> findAll(Pageable pageable);
    boolean existsByIdempotencyKey(String idempotencyKey);
}
