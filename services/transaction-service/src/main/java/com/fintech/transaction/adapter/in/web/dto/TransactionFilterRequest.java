package com.fintech.transaction.adapter.in.web.dto;

import com.fintech.transaction.domain.model.TransactionStatus;
import com.fintech.transaction.domain.model.TransactionType;
import lombok.Data;

import java.time.Instant;

@Data
public class TransactionFilterRequest {
    private TransactionStatus status;
    private TransactionType type;
    private Instant startDate;
    private Instant endDate;
}
