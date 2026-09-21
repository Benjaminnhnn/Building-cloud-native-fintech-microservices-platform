package com.fintech.ledger.adapter.in.web;

import com.fintech.ledger.adapter.in.web.dto.*;
import com.fintech.ledger.domain.model.AccountBalance;
import com.fintech.ledger.domain.model.Journal;
import com.fintech.ledger.domain.model.LedgerEntry;
import com.fintech.ledger.domain.port.in.LedgerServicePort;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface LedgerMapper {
    LedgerServicePort.CreateJournalCommand toCommand(CreateJournalRequest request);
    JournalResponse toResponse(Journal journal);
    
    @Mapping(source = "journal.id", target = "journalId")
    LedgerEntryResponse toResponse(LedgerEntry entry);
    
    AccountBalanceResponse toResponse(AccountBalance balance);
    ReconciliationResponse toResponse(LedgerServicePort.ReconciliationResult result);
}
