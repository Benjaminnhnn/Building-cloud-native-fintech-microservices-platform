package com.fintech.transaction.adapter.in.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fintech.transaction.domain.event.TransactionCompletedEvent;
import com.fintech.transaction.domain.event.TransactionFailedEvent;
import com.fintech.transaction.port.out.TransactionRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentEventConsumer {

    private final TransactionRepositoryPort repository;
    private final ObjectMapper objectMapper;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @KafkaListener(topics = "payment.processed", groupId = "transaction-service")
    @Transactional
    public void onPaymentProcessed(String payload) throws JsonProcessingException {
        JsonNode event = objectMapper.readTree(payload);
        UUID transactionId = UUID.fromString(event.path("transactionId").asText());
        log.info("Received payment.processed for transaction {}", transactionId);
        
        repository.findById(transactionId).ifPresent(tx -> {
            tx.complete();
            repository.save(tx);
            TransactionCompletedEvent completedEvent = new TransactionCompletedEvent();
            completedEvent.setTransactionId(tx.getId());
            completedEvent.setSourceAccountId(tx.getSourceAccountId());
            completedEvent.setDestinationAccountId(tx.getDestinationAccountId());
            completedEvent.setAmount(tx.getAmount());
            completedEvent.setCurrency(tx.getCurrency());
            completedEvent.setReferenceId(tx.getReferenceId());
            publish("transaction.completed", tx.getId().toString(), completedEvent);
        });
    }

    @KafkaListener(topics = "payment.failed", groupId = "transaction-service")
    @Transactional
    public void onPaymentFailed(String payload) throws JsonProcessingException {
        JsonNode event = objectMapper.readTree(payload);
        UUID transactionId = UUID.fromString(event.path("transactionId").asText());
        String reason = event.path("reason").asText("Payment failed");
        log.info("Received payment.failed for transaction {} due to {}", transactionId, reason);
        
        repository.findById(transactionId).ifPresent(tx -> {
            tx.fail(reason);
            repository.save(tx);
            TransactionFailedEvent failedEvent = new TransactionFailedEvent();
            failedEvent.setTransactionId(tx.getId());
            failedEvent.setReason(reason);
            publish("transaction.failed", tx.getId().toString(), failedEvent);
        });
    }

    private void publish(String topic, String key, Object event) {
        try {
            kafkaTemplate.send(topic, key, objectMapper.writeValueAsString(event));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to serialize transaction event", exception);
        }
    }
}
