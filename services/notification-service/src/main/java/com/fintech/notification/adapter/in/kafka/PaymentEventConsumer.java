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
public class PaymentEventConsumer {
    private final NotificationServicePort notificationService;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "payment.processed", groupId = "notification-service-group")
    public void consumePaymentProcessed(String message) {
        try {
            JsonNode event = objectMapper.readTree(message);
            if (!event.hasNonNull("userId") || !event.hasNonNull("recipient")) {
                log.info("Skipping payment notification without user routing data: {}", event.path("paymentId").asText());
                return;
            }
            notificationService.sendNotification(SendNotificationCommand.builder()
                    .userId(UUID.fromString(event.path("userId").asText()))
                    .type(NotificationType.EMAIL)
                    .recipient(event.path("recipient").asText())
                    .priority(NotificationPriority.NORMAL)
                    .templateId("PAYMENT_RECEIPT")
                    .templateVariables(Map.of(
                            "amount", event.path("amount").asText(),
                            "transactionId", event.path("transactionId").asText()))
                    .build());
        } catch (Exception exception) {
            log.error("Failed to process payment.processed event", exception);
        }
    }
}
