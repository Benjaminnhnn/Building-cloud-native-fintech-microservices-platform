package com.fintech.ledger.adapter.in.kafka;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fintech.ledger.domain.model.EntryType;
import com.fintech.ledger.domain.port.in.LedgerServicePort;
import com.fintech.ledger.domain.port.out.JournalRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class TransactionEventConsumer {

    private final LedgerServicePort ledgerService;
    private final JournalRepositoryPort journalRepository;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "transaction.completed", groupId = "ledger-service-group")
    public void handleTransactionCompleted(String payload) {
        try {
            JsonNode event = objectMapper.readTree(payload);
            UUID transactionId = UUID.fromString(event.path("transactionId").asText());
            String referenceId = event.path("referenceId").asText(transactionId.toString());

            if (journalRepository.findByReferenceId(referenceId).isPresent()) {
                log.info("Ledger journal already exists for transaction {}", transactionId);
                return;
            }

            UUID sourceAccountId = UUID.fromString(event.path("sourceAccountId").asText());
            UUID destinationAccountId = UUID.fromString(event.path("destinationAccountId").asText());
            BigDecimal amount = event.path("amount").decimalValue();
            String currency = event.path("currency").asText("VND");

            LedgerServicePort.EntryItem debit = LedgerServicePort.EntryItem.builder()
                    .accountId(sourceAccountId)
                    .entryType(EntryType.DEBIT)
                    .amount(amount)
                    .description("Transaction debit")
                    .build();
            LedgerServicePort.EntryItem credit = LedgerServicePort.EntryItem.builder()
                    .accountId(destinationAccountId)
                    .entryType(EntryType.CREDIT)
                    .amount(amount)
                    .description("Transaction credit")
                    .build();

            ledgerService.createJournal(LedgerServicePort.CreateJournalCommand.builder()
                    .description("Journal for transaction " + transactionId)
                    .referenceId(referenceId)
                    .referenceType("TRANSACTION")
                    .currency(currency)
                    .entries(List.of(debit, credit))
                    .build());
            log.info("Created double-entry journal for transaction {}", transactionId);
        } catch (Exception exception) {
            log.error("Failed to process transaction.completed event", exception);
            throw new IllegalStateException("Unable to create ledger journal", exception);
        }
    }

    @KafkaListener(topics = "payment.processed", groupId = "ledger-payment-service-group")
    public void handlePaymentProcessed(String payload) {
        log.debug("Payment processed event observed; the transaction.completed event owns ledger posting: {}", payload);
    }
}
