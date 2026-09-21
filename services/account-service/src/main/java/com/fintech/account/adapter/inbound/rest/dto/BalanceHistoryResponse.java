package com.fintech.account.adapter.inbound.rest.dto;

import com.fintech.account.domain.model.OperationType;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
public class BalanceHistoryResponse {
    private UUID id;
    private UUID accountId;
    private BigDecimal previousBalance;
    private BigDecimal newBalance;
    private BigDecimal changeAmount;
    private OperationType operationType;
    private String referenceId;
    private String referenceType;
    private Instant createdAt;
}
