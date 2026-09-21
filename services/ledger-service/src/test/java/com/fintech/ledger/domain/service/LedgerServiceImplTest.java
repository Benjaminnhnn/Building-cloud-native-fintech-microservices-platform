package com.fintech.ledger.domain.service;

import com.fintech.ledger.domain.model.AccountBalance;
import com.fintech.ledger.domain.model.EntryType;
import com.fintech.ledger.domain.model.Journal;
import com.fintech.ledger.domain.port.in.LedgerServicePort;
import com.fintech.ledger.domain.port.out.AccountBalanceRepositoryPort;
import com.fintech.ledger.domain.port.out.JournalRepositoryPort;
import com.fintech.ledger.domain.port.out.LedgerEntryRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LedgerServiceImplTest {

    @Mock private JournalRepositoryPort journalRepository;
    @Mock private LedgerEntryRepositoryPort entryRepository;
    @Mock private AccountBalanceRepositoryPort balanceRepository;
    private LedgerServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new LedgerServiceImpl(journalRepository, entryRepository, balanceRepository);
    }

    @Test
    void createsBalancedDoubleEntryJournalAndUpdatesBalances() {
        UUID source = UUID.randomUUID();
        UUID destination = UUID.randomUUID();
        BigDecimal amount = new BigDecimal("125.50");
        LedgerServicePort.CreateJournalCommand command = LedgerServicePort.CreateJournalCommand.builder()
                .referenceId("TXN-100")
                .referenceType("TRANSACTION")
                .currency("VND")
                .entries(List.of(
                        LedgerServicePort.EntryItem.builder().accountId(source).entryType(EntryType.DEBIT).amount(amount).build(),
                        LedgerServicePort.EntryItem.builder().accountId(destination).entryType(EntryType.CREDIT).amount(amount).build()))
                .build();
        when(journalRepository.save(any(Journal.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(balanceRepository.findByAccountId(any(UUID.class))).thenReturn(Optional.empty());

        Journal journal = service.createJournal(command);

        assertThat(journal.getTotalAmount()).isEqualByComparingTo(amount);
        assertThat(journal.getEntries()).hasSize(2);
        ArgumentCaptor<AccountBalance> captor = ArgumentCaptor.forClass(AccountBalance.class);
        verify(balanceRepository, org.mockito.Mockito.times(2)).save(captor.capture());
        assertThat(captor.getAllValues()).extracting(AccountBalance::getBalance)
                .containsExactlyInAnyOrder(amount.negate(), amount);
    }

    @Test
    void rejectsUnbalancedJournal() {
        LedgerServicePort.CreateJournalCommand command = LedgerServicePort.CreateJournalCommand.builder()
                .currency("VND")
                .entries(List.of(
                        LedgerServicePort.EntryItem.builder().accountId(UUID.randomUUID()).entryType(EntryType.DEBIT).amount(BigDecimal.TEN).build(),
                        LedgerServicePort.EntryItem.builder().accountId(UUID.randomUUID()).entryType(EntryType.CREDIT).amount(BigDecimal.ONE).build()))
                .build();

        assertThatThrownBy(() -> service.createJournal(command))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must balance");
    }
}
