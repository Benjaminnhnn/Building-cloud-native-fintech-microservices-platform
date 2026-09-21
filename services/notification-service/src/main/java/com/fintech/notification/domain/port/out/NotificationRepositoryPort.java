package com.fintech.notification.domain.port.out;

import com.fintech.notification.domain.model.Notification;
import com.fintech.notification.domain.model.NotificationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationRepositoryPort {
    Notification save(Notification notification);
    Optional<Notification> findById(UUID id);
    Page<Notification> findByUserId(UUID userId, Pageable pageable);
    Page<Notification> findAll(Pageable pageable);
    List<Notification> findByStatus(NotificationStatus status);
}
