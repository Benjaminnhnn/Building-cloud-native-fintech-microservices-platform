package com.fintech.ledger.adapter.in.web;

import com.fintech.ledger.adapter.in.web.dto.*;
import com.fintech.ledger.domain.port.in.LedgerServicePort;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/ledger")
@RequiredArgsConstructor
public class LedgerController {

    private final LedgerServicePort ledgerServicePort;
    private final LedgerMapper ledgerMapper;

    @PostMapping("/journals")
    @ResponseStatus(HttpStatus.CREATED)
    public JournalResponse createJournal(@Valid @RequestBody CreateJournalRequest request) {
        return ledgerMapper.toResponse(ledgerServicePort.createJournal(ledgerMapper.toCommand(request)));
    }

    @GetMapping("/journals/{id}")
    public JournalResponse getJournal(@PathVariable UUID id) {
        return ledgerMapper.toResponse(ledgerServicePort.getJournalById(id));
    }

    @GetMapping("/journals/reference/{referenceId}")
    public JournalResponse getJournalByReferenceId(@PathVariable String referenceId) {
        return ledgerMapper.toResponse(ledgerServicePort.getJournalByReferenceId(referenceId));
    }

    @GetMapping("/journals")
    public Page<JournalResponse> listJournals(Pageable pageable) {
        return ledgerServicePort.listJournals(pageable).map(ledgerMapper::toResponse);
    }

    @GetMapping("/entries/account/{accountId}")
    public Page<LedgerEntryResponse> listEntriesByAccount(@PathVariable UUID accountId, Pageable pageable) {
        return ledgerServicePort.getEntriesByAccountId(accountId, pageable).map(ledgerMapper::toResponse);
    }

    @GetMapping("/balance/{accountId}")
    public AccountBalanceResponse getAccountBalance(@PathVariable UUID accountId) {
        return ledgerMapper.toResponse(ledgerServicePort.getAccountBalance(accountId));
    }

    @PostMapping("/reconcile/{accountId}")
    public ReconciliationResponse reconcile(@PathVariable UUID accountId) {
        return ledgerMapper.toResponse(ledgerServicePort.reconcile(accountId));
    }
}
