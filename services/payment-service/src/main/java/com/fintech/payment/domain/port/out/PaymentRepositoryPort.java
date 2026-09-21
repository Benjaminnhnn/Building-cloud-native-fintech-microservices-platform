package com.fintech.payment.domain.port.out;

import com.fintech.payment.domain.model.Payment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;
import java.util.UUID;

public interface PaymentRepositoryPort {
    Payment save(Payment payment);
    Optional<Payment> findById(UUID id);
    Optional<Payment> findByTransactionId(UUID transactionId);
    Page<Payment> findAll(Pageable pageable);
    Page<Payment> findByUserId(UUID userId, Pageable pageable);
}
