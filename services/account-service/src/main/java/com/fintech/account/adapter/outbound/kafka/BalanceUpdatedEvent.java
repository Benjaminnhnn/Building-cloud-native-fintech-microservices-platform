package com.fintech.account.adapter.outbound.kafka;

import com.fintech.account.domain.model.OperationType;
import lombok.*;

import java.math.BigDecimal;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BalanceUpdatedEvent extends DomainEvent {
    private UUID accountId;
    private BigDecimal previousBalance;
    private BigDecimal newBalance;
    private BigDecimal changeAmount;
    private OperationType operationType;
    private String referenceId;
}
