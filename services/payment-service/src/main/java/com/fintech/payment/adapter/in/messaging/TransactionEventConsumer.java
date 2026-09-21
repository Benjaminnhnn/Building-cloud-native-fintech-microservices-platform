package com.fintech.payment.adapter.in.messaging;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fintech.payment.domain.model.PaymentMethod;
import com.fintech.payment.domain.port.in.PaymentServicePort;
import com.fintech.payment.domain.port.in.ProcessPaymentCommand;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class TransactionEventConsumer {

    private final PaymentServicePort paymentService;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "transaction.initiated")
    public void consumeTransactionInitiated(String message) {
        try {
            log.info("Received transaction.initiated event");
            JsonNode event = objectMapper.readTree(message);
            ProcessPaymentCommand command = ProcessPaymentCommand.builder()
                    .transactionId(UUID.fromString(event.get("transactionId").asText()))
                    .amount(new BigDecimal(event.get("amount").asText()))
                    .currency(event.has("currency") ? event.get("currency").asText() : "VND")
                    .paymentMethod(event.hasNonNull("paymentMethod")
                            ? PaymentMethod.valueOf(event.get("paymentMethod").asText())
                            : PaymentMethod.BANK_TRANSFER)
                    .provider(event.has("provider") ? event.get("provider").asText() : "SYSTEM")
                    .build();
            paymentService.processPayment(command);
        } catch (Exception e) {
            log.error("Failed to process transaction.initiated event", e);
        }
    }
}
