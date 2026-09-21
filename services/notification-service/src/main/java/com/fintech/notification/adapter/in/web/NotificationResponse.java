package com.fintech.notification.adapter.in.web;

import com.fintech.notification.domain.model.NotificationPriority;
import com.fintech.notification.domain.model.NotificationStatus;
import com.fintech.notification.domain.model.NotificationType;
import lombok.Data;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Data
public class NotificationResponse {
    private UUID id;
    private UUID userId;
    private NotificationType type;
    private String channel;
    private String recipient;
    private String subject;
    private String body;
    private NotificationStatus status;
    private String failureReason;
    private Instant sentAt;
    private Instant deliveredAt;
    private int retryCount;
    private NotificationPriority priority;
    private String templateId;
    private Map<String, String> templateVariables;
    private Instant createdAt;
    private Instant updatedAt;
}
