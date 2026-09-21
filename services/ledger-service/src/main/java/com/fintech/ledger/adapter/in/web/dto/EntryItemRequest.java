package com.fintech.ledger.adapter.in.web.dto;

import com.fintech.ledger.domain.model.EntryType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
public class EntryItemRequest {
    @NotNull
    private UUID accountId;
    @NotNull
    private EntryType entryType;
    @Positive
    private BigDecimal amount;
    private String description;
}
