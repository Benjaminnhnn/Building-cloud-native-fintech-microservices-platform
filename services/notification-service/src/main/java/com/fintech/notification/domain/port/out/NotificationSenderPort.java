package com.fintech.notification.domain.port.out;

import com.fintech.notification.domain.model.Notification;
import com.fintech.notification.domain.model.NotificationType;

public interface NotificationSenderPort {
    boolean send(Notification notification);
    NotificationType supports();
}
