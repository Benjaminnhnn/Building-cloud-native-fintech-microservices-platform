package com.fintech.notification.adapter.out.sender;

import com.fintech.notification.domain.model.Notification;
import com.fintech.notification.domain.model.NotificationType;
import com.fintech.notification.domain.port.out.NotificationSenderPort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class PushNotificationSender implements NotificationSenderPort {
    @Override
    public boolean send(Notification notification) {
        log.info("Sending PUSH to token {}: Subject: {}, Body: {}", notification.getRecipient(), notification.getSubject(), notification.getBody());
        // Mock success
        return true;
    }

    @Override
    public NotificationType supports() {
        return NotificationType.PUSH;
    }
}
