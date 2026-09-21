package com.fintech.notification.adapter.in.web;

import com.fintech.notification.domain.model.NotificationPriority;
import com.fintech.notification.domain.model.NotificationType;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Map;
import java.util.UUID;

@Data
public class SendNotificationRequest {
    @NotNull
    private UUID userId;
    @NotNull
    private NotificationType type;
    private String recipient;
    private String subject;
    private String body;
    private NotificationPriority priority;
    private String templateId;
    private Map<String, String> templateVariables;
}
