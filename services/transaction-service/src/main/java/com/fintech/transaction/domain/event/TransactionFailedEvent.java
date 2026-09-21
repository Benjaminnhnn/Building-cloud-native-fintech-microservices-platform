package com.fintech.transaction.domain.event;

import lombok.Getter;
import lombok.Setter;
import java.util.UUID;

@Getter
@Setter
public class TransactionFailedEvent extends DomainEvent {
    private UUID transactionId;
    private String reason;
}
