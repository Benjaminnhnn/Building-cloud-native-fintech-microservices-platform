package com.fintech.account.adapter.inbound.kafka;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fintech.account.domain.model.AccountType;
import com.fintech.account.domain.port.inbound.AccountServicePort;
import com.fintech.account.domain.port.inbound.CreateAccountCommand;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class UserEventConsumer {

    private final AccountServicePort accountServicePort;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "user.created", groupId = "account-service-group")
    public void handleUserCreatedEvent(String message) {
        try {
            JsonNode event = objectMapper.readTree(message);
            UUID userId = UUID.fromString(event.get("userId").asText());
            log.info("Received user.created event for userId: {}", userId);

            CreateAccountCommand command = CreateAccountCommand.builder()
                    .userId(userId)
                    .accountType(AccountType.CHECKING)
                    .currency("VND")
                    .build();

            accountServicePort.createAccount(command);
            log.info("Default CHECKING account created for userId: {}", userId);
        } catch (Exception e) {
            log.error("Failed to process user.created event", e);
        }
    }
}
