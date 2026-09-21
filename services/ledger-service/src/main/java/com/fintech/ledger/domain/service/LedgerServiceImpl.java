package com.fintech.ledger.domain.service;

import com.fintech.ledger.domain.model.*;
import com.fintech.ledger.domain.port.in.LedgerServicePort;
import com.fintech.ledger.domain.port.out.AccountBalanceRepositoryPort;
import com.fintech.ledger.domain.port.out.JournalRepositoryPort;
import com.fintech.ledger.domain.port.out.LedgerEntryRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LedgerServiceImpl implements LedgerServicePort {

    private final JournalRepositoryPort journalRepositoryPort;
    private final LedgerEntryRepositoryPort ledgerEntryRepositoryPort;
    private final AccountBalanceRepositoryPort accountBalanceRepositoryPort;

    @Override
    @Transactional
    public Journal createJournal(CreateJournalCommand command) {
        BigDecimal totalDebits = command.getEntries().stream()
                .filter(e -> e.getEntryType() == EntryType.DEBIT)
                .map(EntryItem::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalCredits = command.getEntries().stream()
                .filter(e -> e.getEntryType() == EntryType.CREDIT)
                .map(EntryItem::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (totalDebits.compareTo(totalCredits) != 0) {
            throw new IllegalArgumentException("Journal entries must balance. Debits: " + totalDebits + ", Credits: " + totalCredits);
        }

        Journal journal = Journal.builder()
                .description(command.getDescription())
                .referenceId(command.getReferenceId())
                .referenceType(command.getReferenceType())
                .currency(command.getCurrency())
                .status(JournalStatus.POSTED)
                .postedAt(Instant.now())
                .totalAmount(totalDebits)
                .build();

        for (EntryItem item : command.getEntries()) {
            LedgerEntry entry = LedgerEntry.builder()
                    .accountId(item.getAccountId())
                    .entryType(item.getEntryType())
                    .amount(item.getAmount())
                    .currency(command.getCurrency())
                    .description(item.getDescription())
                    .build();
            journal.addEntry(entry);
        }

        Journal savedJournal = journalRepositoryPort.save(journal);

        // Update balances
        for (LedgerEntry entry : savedJournal.getEntries()) {
            updateAccountBalance(entry);
        }

        return savedJournal;
    }

    private void updateAccountBalance(LedgerEntry entry) {
        AccountBalance balance = accountBalanceRepositoryPort.findByAccountId(entry.getAccountId())
                .orElseGet(() -> AccountBalance.builder()
                        .accountId(entry.getAccountId())
                        .totalDebits(BigDecimal.ZERO)
                        .totalCredits(BigDecimal.ZERO)
                        .balance(BigDecimal.ZERO)
                        .currency(entry.getCurrency())
                        .build());

        if (entry.getEntryType() == EntryType.DEBIT) {
            balance.setTotalDebits(balance.getTotalDebits().add(entry.getAmount()));
        } else {
            balance.setTotalCredits(balance.getTotalCredits().add(entry.getAmount()));
        }

        balance.setBalance(balance.getTotalCredits().subtract(balance.getTotalDebits()));
        balance.setLastEntryAt(Instant.now());

        accountBalanceRepositoryPort.save(balance);
    }

    @Override
    @Transactional(readOnly = true)
    public Journal getJournalById(UUID id) {
        return journalRepositoryPort.findById(id).orElseThrow(() -> new IllegalArgumentException("Journal not found"));
    }

    @Override
    @Transactional(readOnly = true)
    public Journal getJournalByReferenceId(String referenceId) {
        return journalRepositoryPort.findByReferenceId(referenceId).orElseThrow(() -> new IllegalArgumentException("Journal not found"));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<LedgerEntry> getEntriesByAccountId(UUID accountId, Pageable pageable) {
        return ledgerEntryRepositoryPort.findByAccountId(accountId, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public AccountBalance getAccountBalance(UUID accountId) {
        return accountBalanceRepositoryPort.findByAccountId(accountId)
                .orElseThrow(() -> new IllegalArgumentException("Account balance not found"));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Journal> listJournals(Pageable pageable) {
        return journalRepositoryPort.findAll(pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public ReconciliationResult reconcile(UUID accountId) {
        AccountBalance balance = getAccountBalance(accountId);
        
        BigDecimal sumDebits = ledgerEntryRepositoryPort.sumAmountByAccountIdAndEntryType(accountId, EntryType.DEBIT.name());
        BigDecimal sumCredits = ledgerEntryRepositoryPort.sumAmountByAccountIdAndEntryType(accountId, EntryType.CREDIT.name());
        
        if (sumDebits == null) sumDebits = BigDecimal.ZERO;
        if (sumCredits == null) sumCredits = BigDecimal.ZERO;

        BigDecimal expectedBalance = sumCredits.subtract(sumDebits);
        BigDecimal actualBalance = balance.getBalance();
        
        boolean isBalanced = expectedBalance.compareTo(actualBalance) == 0;
        BigDecimal discrepancy = actualBalance.subtract(expectedBalance);

        return ReconciliationResult.builder()
                .accountId(accountId)
                .expectedBalance(expectedBalance)
                .actualBalance(actualBalance)
                .isBalanced(isBalanced)
                .discrepancy(discrepancy)
                .checkedAt(Instant.now())
                .build();
    }
}
