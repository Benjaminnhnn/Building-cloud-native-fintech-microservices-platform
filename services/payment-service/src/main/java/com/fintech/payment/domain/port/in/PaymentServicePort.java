package com.fintech.payment.domain.port.in;

import com.fintech.payment.domain.model.Payment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface PaymentServicePort {
    Payment processPayment(ProcessPaymentCommand command);
    Payment getById(UUID id);
    Payment getByTransactionId(UUID transactionId);
    Page<Payment> listPayments(Pageable pageable);
    Payment refundPayment(UUID id, String reason);
    Page<Payment> listByUserId(UUID userId, Pageable pageable);
}
