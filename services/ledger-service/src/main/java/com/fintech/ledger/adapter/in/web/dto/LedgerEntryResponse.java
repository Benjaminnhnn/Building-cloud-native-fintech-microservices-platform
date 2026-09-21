package com.fintech.ledger.adapter.in.web.dto;

import com.fintech.ledger.domain.model.EntryType;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
public class LedgerEntryResponse {
    private UUID id;
    private UUID journalId;
    private UUID accountId;
    private EntryType entryType;
    private BigDecimal amount;
    private String currency;
    private String description;
    private Instant createdAt;
}
