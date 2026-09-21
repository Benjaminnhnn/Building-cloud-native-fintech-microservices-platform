package com.fintech.payment.domain.service;

import com.fintech.payment.domain.event.PaymentProcessedEvent;
import com.fintech.payment.domain.model.Payment;
import com.fintech.payment.domain.model.PaymentMethod;
import com.fintech.payment.domain.model.PaymentStatus;
import com.fintech.payment.domain.port.in.ProcessPaymentCommand;
import com.fintech.payment.domain.port.out.EventPublisherPort;
import com.fintech.payment.domain.port.out.PaymentGatewayPort;
import com.fintech.payment.domain.port.out.PaymentGatewayResponse;
import com.fintech.payment.domain.port.out.PaymentRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceImplTest {

    @Mock private PaymentRepositoryPort repository;
    @Mock private PaymentGatewayPort gateway;
    @Mock private EventPublisherPort eventPublisher;
    private PaymentServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new PaymentServiceImpl(repository, gateway, eventPublisher);
        when(repository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void completesPaymentAndPublishesProcessedEvent() {
        when(gateway.processPayment(any())).thenReturn(PaymentGatewayResponse.builder()
                .success(true)
                .providerReference("GW-123")
                .message("ok")
                .build());
        ProcessPaymentCommand command = ProcessPaymentCommand.builder()
                .transactionId(UUID.randomUUID())
                .amount(new BigDecimal("500.00"))
                .currency("VND")
                .paymentMethod(PaymentMethod.BANK_TRANSFER)
                .provider("MOCK")
                .build();

        Payment payment = service.processPayment(command);

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.COMPLETED);
        assertThat(payment.getProviderReference()).isEqualTo("GW-123");
        verify(eventPublisher).publish(any(PaymentProcessedEvent.class));
    }
}
