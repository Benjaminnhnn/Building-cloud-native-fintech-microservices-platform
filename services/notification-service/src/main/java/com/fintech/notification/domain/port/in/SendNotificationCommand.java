package com.fintech.notification.domain.port.in;

import com.fintech.notification.domain.model.NotificationPriority;
import com.fintech.notification.domain.model.NotificationType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SendNotificationCommand {
    private UUID userId;
    private NotificationType type;
    private String recipient;
    private String subject;
    private String body;
    private NotificationPriority priority;
    private String templateId;
    private Map<String, String> templateVariables;
}
