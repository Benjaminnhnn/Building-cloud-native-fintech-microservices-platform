package com.fintech.transaction.domain.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fintech.transaction.domain.event.TransactionCompletedEvent;
import com.fintech.transaction.domain.event.TransactionFailedEvent;
import com.fintech.transaction.domain.event.TransactionInitiatedEvent;
import com.fintech.transaction.domain.model.Transaction;
import com.fintech.transaction.port.in.CreateTransactionCommand;
import com.fintech.transaction.port.in.TransactionServicePort;
import com.fintech.transaction.port.out.TransactionRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class TransactionServiceImpl implements TransactionServicePort {

    private final TransactionRepositoryPort repository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final StringRedisTemplate redisTemplate;

    private static final String IDEMPOTENCY_KEY_PREFIX = "idem:txn:";

    @Override
    @Transactional
    public Transaction createTransaction(CreateTransactionCommand command) {
        String redisKey = IDEMPOTENCY_KEY_PREFIX + command.getIdempotencyKey();
        Boolean isNewKey = redisTemplate.opsForValue().setIfAbsent(redisKey, "PENDING", Duration.ofHours(24));
        
        if (Boolean.FALSE.equals(isNewKey)) {
            return repository.findByIdempotencyKey(command.getIdempotencyKey())
                    .orElseThrow(() -> new IllegalStateException("Transaction is being processed"));
        }

        if (repository.existsByIdempotencyKey(command.getIdempotencyKey())) {
            return repository.findByIdempotencyKey(command.getIdempotencyKey()).get();
        }

        String referenceId = generateReferenceId();

        Transaction transaction = Transaction.builder()
                .sourceAccountId(command.getSourceAccountId())
                .destinationAccountId(command.getDestinationAccountId())
                .amount(command.getAmount())
                .currency(command.getCurrency() != null ? command.getCurrency() : "VND")
                .type(command.getType())
                .description(command.getDescription())
                .referenceId(referenceId)
                .idempotencyKey(command.getIdempotencyKey())
                .build();

        transaction = repository.save(transaction);
        
        redisTemplate.opsForValue().set(redisKey, transaction.getId().toString(), Duration.ofHours(24));

        TransactionInitiatedEvent event = new TransactionInitiatedEvent();
        event.setTransactionId(transaction.getId());
        event.setSourceAccountId(transaction.getSourceAccountId());
        event.setDestinationAccountId(transaction.getDestinationAccountId());
        event.setAmount(transaction.getAmount());
        event.setCurrency(transaction.getCurrency());
        event.setType(transaction.getType());
        
        publish("transaction.initiated", transaction.getId().toString(), event);

        return transaction;
    }

    private String generateReferenceId() {
        String dateStr = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        int randomNum = ThreadLocalRandom.current().nextInt(1000, 9999);
        return "TXN-" + dateStr + "-" + randomNum;
    }

    @Override
    public Transaction getById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Transaction not found"));
    }

    @Override
    public Transaction getByReferenceId(String referenceId) {
        return repository.findByReferenceId(referenceId)
                .orElseThrow(() -> new IllegalArgumentException("Transaction not found"));
    }

    @Override
    public Page<Transaction> listByAccountId(UUID accountId, Pageable pageable) {
        return repository.findBySourceAccountIdOrDestinationAccountId(accountId, accountId, pageable);
    }

    @Override
    public Page<Transaction> listAll(Pageable pageable) {
        return repository.findAll(pageable);
    }

    @Override
    @Transactional
    public void processTransaction(UUID id) {
        Transaction transaction = getById(id);
        transaction.markProcessing();
        repository.save(transaction);
    }

    @Override
    @Transactional
    public Transaction reverseTransaction(UUID id) {
        Transaction transaction = getById(id);
        transaction.reverse();
        return repository.save(transaction);
    }

    private void publish(String topic, String key, Object event) {
        try {
            kafkaTemplate.send(topic, key, objectMapper.writeValueAsString(event));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to serialize transaction event", exception);
        }
    }
}
