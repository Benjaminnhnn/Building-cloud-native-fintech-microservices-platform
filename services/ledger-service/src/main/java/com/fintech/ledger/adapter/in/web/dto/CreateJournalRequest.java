package com.fintech.ledger.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class CreateJournalRequest {
    private String description;
    @NotBlank
    private String referenceId;
    @NotNull
    private String referenceType;
    private String currency;
    @NotEmpty
    @Size(min=2)
    private List<EntryItemRequest> entries;
}
