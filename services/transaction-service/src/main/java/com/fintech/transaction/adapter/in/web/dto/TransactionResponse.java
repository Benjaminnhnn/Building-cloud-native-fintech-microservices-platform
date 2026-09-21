package com.fintech.transaction.adapter.in.web.dto;

import com.fintech.transaction.domain.model.TransactionStatus;
import com.fintech.transaction.domain.model.TransactionType;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
public class TransactionResponse {
    private UUID id;
    private UUID sourceAccountId;
    private UUID destinationAccountId;
    private BigDecimal amount;
    private String currency;
    private TransactionType type;
    private TransactionStatus status;
    private String description;
    private String referenceId;
    private String failureReason;
    private Instant completedAt;
    private Instant createdAt;
}
