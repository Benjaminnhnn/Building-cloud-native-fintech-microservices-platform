package com.fintech.notification.domain.port.in;

import com.fintech.notification.domain.model.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface NotificationServicePort {
    Notification sendNotification(SendNotificationCommand command);
    Notification getById(UUID id);
    Page<Notification> listByUserId(UUID userId, Pageable pageable);
    void markAsRead(UUID id);
    Page<Notification> listAll(Pageable pageable);
    void retryFailed();
}
