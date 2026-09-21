package com.fintech.notification.domain.port.out;

import com.fintech.notification.domain.model.NotificationTemplate;

import java.util.Optional;

public interface NotificationTemplateRepositoryPort {
    Optional<NotificationTemplate> findByName(String name);
}
