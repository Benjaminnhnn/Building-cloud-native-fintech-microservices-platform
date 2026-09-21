package com.fintech.payment.domain.event;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.UUID;

@Getter @AllArgsConstructor
public class PaymentProcessedEvent extends DomainEvent {
    private final UUID paymentId;
    private final UUID transactionId;
    private final BigDecimal amount;
    private final String providerReference;
}
