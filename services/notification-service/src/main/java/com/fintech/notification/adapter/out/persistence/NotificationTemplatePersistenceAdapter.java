package com.fintech.notification.adapter.out.persistence;

import com.fintech.notification.domain.model.NotificationTemplate;
import com.fintech.notification.domain.port.out.NotificationTemplateRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class NotificationTemplatePersistenceAdapter implements NotificationTemplateRepositoryPort {

    private final NotificationTemplateJpaRepository repository;

    @Override
    public Optional<NotificationTemplate> findByName(String name) {
        return repository.findByName(name);
    }
}
