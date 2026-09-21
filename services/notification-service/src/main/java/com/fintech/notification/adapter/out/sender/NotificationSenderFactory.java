package com.fintech.notification.adapter.out.sender;

import com.fintech.notification.domain.model.NotificationType;
import com.fintech.notification.domain.port.out.NotificationSenderPort;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class NotificationSenderFactory {
    private final Map<NotificationType, NotificationSenderPort> senders = new EnumMap<>(NotificationType.class);

    public NotificationSenderFactory(List<NotificationSenderPort> senderList) {
        for (NotificationSenderPort sender : senderList) {
            senders.put(sender.supports(), sender);
        }
    }

    public NotificationSenderPort getSender(NotificationType type) {
        NotificationSenderPort sender = senders.get(type);
        if (sender == null) {
            throw new IllegalArgumentException("No sender found for type: " + type);
        }
        return sender;
    }
}
