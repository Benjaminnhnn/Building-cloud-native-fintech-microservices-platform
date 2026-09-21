package com.fintech.payment.adapter.out.persistence;

import com.fintech.payment.domain.model.Payment;
import com.fintech.payment.domain.port.out.PaymentRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class PaymentRepositoryAdapter implements PaymentRepositoryPort {

    private final PaymentJpaRepository repository;

    @Override
    public Payment save(Payment payment) {
        return repository.save(payment);
    }

    @Override
    public Optional<Payment> findById(UUID id) {
        return repository.findById(id);
    }

    @Override
    public Optional<Payment> findByTransactionId(UUID transactionId) {
        return repository.findByTransactionId(transactionId);
    }

    @Override
    public Page<Payment> findAll(Pageable pageable) {
        return repository.findAll(pageable);
    }

    @Override
    public Page<Payment> findByUserId(UUID userId, Pageable pageable) {
        return repository.findByUserId(userId, pageable);
    }
}
