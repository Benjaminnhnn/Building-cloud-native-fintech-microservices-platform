package com.fintech.ledger.adapter.in.web.dto;

import com.fintech.ledger.domain.model.JournalStatus;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
public class JournalResponse {
    private UUID id;
    private String description;
    private String referenceId;
    private String referenceType;
    private JournalStatus status;
    private BigDecimal totalAmount;
    private String currency;
    private List<LedgerEntryResponse> entries;
    private Instant postedAt;
    private Instant createdAt;
}
