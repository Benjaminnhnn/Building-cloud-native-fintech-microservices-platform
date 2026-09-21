package com.fintech.notification.domain.service;

import com.fintech.notification.adapter.out.sender.NotificationSenderFactory;
import com.fintech.notification.domain.model.Notification;
import com.fintech.notification.domain.model.NotificationStatus;
import com.fintech.notification.domain.model.NotificationTemplate;
import com.fintech.notification.domain.port.in.NotificationServicePort;
import com.fintech.notification.domain.port.in.SendNotificationCommand;
import com.fintech.notification.domain.port.out.NotificationRepositoryPort;
import com.fintech.notification.domain.port.out.NotificationSenderPort;
import com.fintech.notification.domain.port.out.NotificationTemplateRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationServiceImpl implements NotificationServicePort {

    private final NotificationRepositoryPort notificationRepository;
    private final NotificationTemplateRepositoryPort templateRepository;
    private final NotificationSenderFactory senderFactory;

    @Override
    @Transactional
    public Notification sendNotification(SendNotificationCommand command) {
        Notification notification = Notification.builder()
                .userId(command.getUserId())
                .type(command.getType())
                .recipient(command.getRecipient())
                .subject(command.getSubject())
                .body(command.getBody())
                .priority(command.getPriority())
                .templateId(command.getTemplateId())
                .templateVariables(command.getTemplateVariables())
                .build();

        if (command.getTemplateId() != null) {
            Optional<NotificationTemplate> templateOpt = templateRepository.findByName(command.getTemplateId());
            if (templateOpt.isPresent()) {
                NotificationTemplate template = templateOpt.get();
                notification.setSubject(resolveTemplate(template.getSubject(), command.getTemplateVariables()));
                notification.setBody(resolveTemplate(template.getBody(), command.getTemplateVariables()));
            }
        }

        notification = notificationRepository.save(notification);
        
        // Process async sending
        processSending(notification);
        
        return notification;
    }

    private String resolveTemplate(String text, Map<String, String> variables) {
        if (text == null || variables == null) {
            return text;
        }
        String resolvedText = text;
        for (Map.Entry<String, String> entry : variables.entrySet()) {
            resolvedText = resolvedText.replace("{{" + entry.getKey() + "}}", entry.getValue());
        }
        return resolvedText;
    }

    @Async("notificationTaskExecutor")
    protected void processSending(Notification notification) {
        try {
            notification.markSending();
            notification = notificationRepository.save(notification);

            NotificationSenderPort sender = senderFactory.getSender(notification.getType());
            boolean success = sender.send(notification);

            if (success) {
                notification.markSent();
            } else {
                notification.markFailed("Sender returned false");
            }
        } catch (Exception e) {
            log.error("Failed to send notification: {}", notification.getId(), e);
            notification.markFailed(e.getMessage());
        } finally {
            notificationRepository.save(notification);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Notification getById(UUID id) {
        return notificationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Notification not found"));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Notification> listByUserId(UUID userId, Pageable pageable) {
        return notificationRepository.findByUserId(userId, pageable);
    }

    @Override
    @Transactional
    public void markAsRead(UUID id) {
        Notification notification = getById(id);
        notification.markDelivered();
        notificationRepository.save(notification);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Notification> listAll(Pageable pageable) {
        return notificationRepository.findAll(pageable);
    }

    @Override
    @Transactional
    public void retryFailed() {
        List<Notification> failed = notificationRepository.findByStatus(NotificationStatus.FAILED);
        for (Notification notification : failed) {
            if (notification.shouldRetry()) {
                processSending(notification);
            }
        }
    }
}
