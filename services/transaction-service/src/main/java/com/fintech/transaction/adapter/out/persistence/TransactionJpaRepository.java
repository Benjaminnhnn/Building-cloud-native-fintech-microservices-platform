package com.fintech.transaction.adapter.out.persistence;

import com.fintech.transaction.domain.model.Transaction;
import com.fintech.transaction.domain.model.TransactionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TransactionJpaRepository extends JpaRepository<Transaction, UUID> {
    Optional<Transaction> findByReferenceId(String referenceId);
    Optional<Transaction> findByIdempotencyKey(String idempotencyKey);
    boolean existsByIdempotencyKey(String idempotencyKey);
    
    Page<Transaction> findBySourceAccountIdOrDestinationAccountIdOrderByCreatedAtDesc(
            UUID sourceAccountId, UUID destinationAccountId, Pageable pageable);
            
    List<Transaction> findByStatusAndCreatedAtBefore(TransactionStatus status, Instant time);
}
