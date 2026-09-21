package com.fintech.payment.domain.service;

import com.fintech.payment.domain.event.PaymentFailedEvent;
import com.fintech.payment.domain.event.PaymentProcessedEvent;
import com.fintech.payment.domain.event.PaymentRefundedEvent;
import com.fintech.payment.domain.model.Payment;
import com.fintech.payment.domain.model.PaymentStatus;
import com.fintech.payment.domain.port.in.PaymentServicePort;
import com.fintech.payment.domain.port.in.ProcessPaymentCommand;
import com.fintech.payment.domain.port.out.EventPublisherPort;
import com.fintech.payment.domain.port.out.PaymentGatewayPort;
import com.fintech.payment.domain.port.out.PaymentGatewayResponse;
import com.fintech.payment.domain.port.out.PaymentRepositoryPort;
import com.fintech.payment.domain.port.out.PaymentRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentServicePort {

    private final PaymentRepositoryPort paymentRepository;
    private final PaymentGatewayPort paymentGateway;
    private final EventPublisherPort eventPublisher;

    @Override
    @Transactional
    public Payment processPayment(ProcessPaymentCommand command) {
        log.info("Processing payment for transaction: {}", command.getTransactionId());

        Payment payment = Payment.builder()
                .transactionId(command.getTransactionId())
                .amount(command.getAmount())
                .currency(command.getCurrency() != null ? command.getCurrency() : "VND")
                .paymentMethod(command.getPaymentMethod())
                .status(PaymentStatus.INITIATED)
                .providerName(command.getProvider())
                .metadata(command.getMetadata())
                .build();

        payment = paymentRepository.save(payment);
        payment.markProcessing();
        payment = paymentRepository.save(payment);

        PaymentRequest gatewayRequest = PaymentRequest.builder()
                .paymentId(payment.getId())
                .transactionId(payment.getTransactionId())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .paymentMethod(payment.getPaymentMethod())
                .providerName(payment.getProviderName())
                .build();

        PaymentGatewayResponse response = paymentGateway.processPayment(gatewayRequest);

        if (response.isSuccess()) {
            payment.complete(response.getProviderReference());
            eventPublisher.publish(new PaymentProcessedEvent(
                    payment.getId(), payment.getTransactionId(), payment.getAmount(), response.getProviderReference()));
        } else {
            payment.fail(response.getMessage());
            eventPublisher.publish(new PaymentFailedEvent(
                    payment.getId(), payment.getTransactionId(), response.getMessage()));
        }

        return paymentRepository.save(payment);
    }

    @Override
    @Transactional(readOnly = true)
    public Payment getById(UUID id) {
        return paymentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Payment not found: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public Payment getByTransactionId(UUID transactionId) {
        return paymentRepository.findByTransactionId(transactionId)
                .orElseThrow(() -> new RuntimeException("Payment not found for transaction: " + transactionId));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Payment> listPayments(Pageable pageable) {
        return paymentRepository.findAll(pageable);
    }

    @Override
    @Transactional
    public Payment refundPayment(UUID id, String reason) {
        Payment payment = getById(id);
        if (payment.getStatus() != PaymentStatus.COMPLETED) {
            throw new IllegalStateException("Only COMPLETED payments can be refunded");
        }

        PaymentGatewayResponse response = paymentGateway.refundPayment(payment.getProviderReference(), payment.getAmount());

        if (response.isSuccess()) {
            payment.refund();
            payment = paymentRepository.save(payment);
            eventPublisher.publish(new PaymentRefundedEvent(payment.getId(), payment.getTransactionId(), payment.getAmount()));
            return payment;
        } else {
            throw new RuntimeException("Refund failed: " + response.getMessage());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Payment> listByUserId(UUID userId, Pageable pageable) {
        return paymentRepository.findByUserId(userId, pageable);
    }
}
