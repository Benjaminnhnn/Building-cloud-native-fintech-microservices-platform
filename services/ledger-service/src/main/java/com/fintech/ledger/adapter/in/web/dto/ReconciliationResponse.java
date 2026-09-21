package com.fintech.ledger.adapter.in.web.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
public class ReconciliationResponse {
    private UUID accountId;
    private BigDecimal expectedBalance;
    private BigDecimal actualBalance;
    private boolean isBalanced;
    private BigDecimal discrepancy;
    private Instant checkedAt;
}
