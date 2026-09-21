package com.fintech.notification.adapter.in.kafka;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fintech.notification.domain.model.NotificationPriority;
import com.fintech.notification.domain.model.NotificationType;
import com.fintech.notification.domain.port.in.NotificationServicePort;
import com.fintech.notification.domain.port.in.SendNotificationCommand;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class TransactionEventConsumer {
    private final NotificationServicePort notificationService;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "transaction.completed", groupId = "notification-service-group")
    public void consumeTransactionCompleted(String message) {
        try {
            JsonNode event = objectMapper.readTree(message);
            if (!event.hasNonNull("userId") || !event.hasNonNull("recipient")) {
                log.info("Skipping transaction notification without user routing data: {}",
                        event.path("transactionId").asText());
                return;
            }
            notificationService.sendNotification(SendNotificationCommand.builder()
                    .userId(UUID.fromString(event.path("userId").asText()))
                    .type(NotificationType.PUSH)
                    .recipient(event.path("recipient").asText())
                    .priority(NotificationPriority.HIGH)
                    .templateId("TRANSACTION_COMPLETED")
                    .templateVariables(Map.of(
                            "amount", event.path("amount").asText(),
                            "currency", event.path("currency").asText("VND")))
                    .build());
        } catch (Exception exception) {
            log.error("Failed to process transaction.completed event", exception);
        }
    }
}
