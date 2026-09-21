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
public class UserEventConsumer {
    private final NotificationServicePort notificationService;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "user.created", groupId = "notification-service-group")
    public void consumeUserCreated(String message) {
        try {
            JsonNode event = objectMapper.readTree(message);
            UUID userId = UUID.fromString(event.path("userId").asText());
            String email = event.path("email").asText();
            String name = event.path("firstName").asText("New User");
            notificationService.sendNotification(SendNotificationCommand.builder()
                    .userId(userId)
                    .type(NotificationType.EMAIL)
                    .recipient(email)
                    .priority(NotificationPriority.NORMAL)
                    .templateId("WELCOME_EMAIL")
                    .templateVariables(Map.of("name", name))
                    .build());
        } catch (Exception exception) {
            log.error("Failed to process user.created event", exception);
        }
    }
}
