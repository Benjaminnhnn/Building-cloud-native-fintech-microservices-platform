package com.fintech.payment.adapter.out.persistence;

import com.fintech.payment.domain.model.Payment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface PaymentJpaRepository extends JpaRepository<Payment, UUID> {
    Optional<Payment> findByTransactionId(UUID transactionId);
    
    @Query(value = "SELECT p.* FROM payments p JOIN payment_methods pm ON p.payment_method = pm.method_type WHERE pm.user_id = :userId", nativeQuery = true)
    Page<Payment> findByUserId(@Param("userId") UUID userId, Pageable pageable);
}
