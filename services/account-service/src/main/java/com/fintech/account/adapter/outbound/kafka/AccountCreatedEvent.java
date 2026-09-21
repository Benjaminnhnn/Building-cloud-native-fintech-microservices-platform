package com.fintech.account.adapter.outbound.kafka;

import com.fintech.account.domain.model.AccountType;
import lombok.*;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AccountCreatedEvent extends DomainEvent {
    private UUID accountId;
    private UUID userId;
    private String accountNumber;
    private AccountType accountType;
    private String currency;
}
