package com.fintech.account.adapter.inbound.rest.dto;

import com.fintech.account.domain.model.AccountStatus;
import com.fintech.account.domain.model.AccountType;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
public class AccountResponse {
    private UUID id;
    private UUID userId;
    private String accountNumber;
    private AccountType accountType;
    private BigDecimal balance;
    private String currency;
    private AccountStatus status;
    private BigDecimal dailyTransactionLimit;
    private Instant createdAt;
    private Instant updatedAt;
}
