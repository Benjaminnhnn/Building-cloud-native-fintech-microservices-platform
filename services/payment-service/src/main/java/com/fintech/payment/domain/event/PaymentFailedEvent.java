package com.fintech.payment.domain.event;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.UUID;

@Getter @AllArgsConstructor
public class PaymentFailedEvent extends DomainEvent {
    private final UUID paymentId;
    private final UUID transactionId;
    private final String reason;
}
