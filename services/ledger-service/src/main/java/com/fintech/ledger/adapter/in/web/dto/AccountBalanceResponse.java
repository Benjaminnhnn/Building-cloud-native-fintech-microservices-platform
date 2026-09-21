package com.fintech.ledger.adapter.in.web.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
public class AccountBalanceResponse {
    private UUID accountId;
    private BigDecimal totalDebits;
    private BigDecimal totalCredits;
    private BigDecimal balance;
    private String currency;
    private Instant lastEntryAt;
}
