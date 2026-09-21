#!/bin/bash
set -e

BASE_DIR="/home/hoang_viet/k8s-fintech-platform/services/notification-service"
SRC_MAIN_JAVA="$BASE_DIR/src/main/java/com/fintech/notification"
SRC_MAIN_RESOURCES="$BASE_DIR/src/main/resources"
DB_MIGRATION="$SRC_MAIN_RESOURCES/db/migration"

mkdir -p "$SRC_MAIN_JAVA/domain/model"
mkdir -p "$SRC_MAIN_JAVA/domain/port/in"
mkdir -p "$SRC_MAIN_JAVA/domain/port/out"
mkdir -p "$SRC_MAIN_JAVA/domain/service"
mkdir -p "$SRC_MAIN_JAVA/adapter/in/web"
mkdir -p "$SRC_MAIN_JAVA/adapter/in/kafka"
mkdir -p "$SRC_MAIN_JAVA/adapter/out/sender"
mkdir -p "$SRC_MAIN_JAVA/adapter/out/persistence"
mkdir -p "$SRC_MAIN_JAVA/config"
mkdir -p "$DB_MIGRATION"

# 1. Main Application
cat << 'APP_EOF' > "$SRC_MAIN_JAVA/NotificationServiceApplication.java"
package com.fintech.notification;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableJpaAuditing
@EnableAsync
public class NotificationServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(NotificationServiceApplication.class, args);
    }
}
APP_EOF

# 2. Domain Models
cat << 'MODEL_EOF' > "$SRC_MAIN_JAVA/domain/model/AuditableEntity.java"
package com.fintech.notification.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;

@Getter
@Setter
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class AuditableEntity {
    @CreatedDate
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at")
    private Instant updatedAt;

    @CreatedBy
    @Column(name = "created_by", updatable = false)
    private String createdBy;

    @LastModifiedBy
    @Column(name = "updated_by")
    private String updatedBy;
}
MODEL_EOF

cat << 'MODEL_EOF' > "$SRC_MAIN_JAVA/domain/model/NotificationType.java"
package com.fintech.notification.domain.model;

public enum NotificationType {
    EMAIL, SMS, PUSH
}
MODEL_EOF

cat << 'MODEL_EOF' > "$SRC_MAIN_JAVA/domain/model/NotificationStatus.java"
package com.fintech.notification.domain.model;

public enum NotificationStatus {
    PENDING, SENDING, SENT, DELIVERED, FAILED, CANCELLED
}
MODEL_EOF

cat << 'MODEL_EOF' > "$SRC_MAIN_JAVA/domain/model/NotificationPriority.java"
package com.fintech.notification.domain.model;

public enum NotificationPriority {
    LOW, NORMAL, HIGH, URGENT
}
MODEL_EOF

cat << 'MODEL_EOF' > "$SRC_MAIN_JAVA/domain/model/Notification.java"
package com.fintech.notification.domain.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "notifications")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Notification extends AuditableEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private NotificationType type;

    @Column(length = 50)
    private String channel;

    @Column(nullable = false)
    private String recipient;

    @Column(length = 500)
    private String subject;

    @Column(columnDefinition = "TEXT")
    private String body;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private NotificationStatus status = NotificationStatus.PENDING;

    @Column(columnDefinition = "TEXT")
    private String failureReason;

    private Instant sentAt;

    private Instant deliveredAt;

    @Builder.Default
    private int retryCount = 0;

    @Builder.Default
    private int maxRetries = 3;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    @Builder.Default
    private NotificationPriority priority = NotificationPriority.NORMAL;

    @Column(length = 100)
    private String templateId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, String> templateVariables;

    public void markSending() {
        this.status = NotificationStatus.SENDING;
    }

    public void markSent() {
        this.status = NotificationStatus.SENT;
        this.sentAt = Instant.now();
    }

    public void markDelivered() {
        this.status = NotificationStatus.DELIVERED;
        this.deliveredAt = Instant.now();
    }

    public void markFailed(String reason) {
        this.failureReason = reason;
        this.retryCount++;
        if (this.retryCount >= this.maxRetries) {
            this.status = NotificationStatus.FAILED;
        } else {
            this.status = NotificationStatus.PENDING;
        }
    }

    public boolean shouldRetry() {
        return this.status != NotificationStatus.SENT 
            && this.status != NotificationStatus.DELIVERED
            && this.retryCount < this.maxRetries;
    }
}
MODEL_EOF

cat << 'MODEL_EOF' > "$SRC_MAIN_JAVA/domain/model/NotificationTemplate.java"
package com.fintech.notification.domain.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "notification_templates")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationTemplate extends AuditableEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private NotificationType type;

    @Column(length = 500)
    private String subject;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String body;

    @Column(length = 500)
    private String description;

    @Column(nullable = false)
    @Builder.Default
    private boolean isActive = true;
}
MODEL_EOF

# 3. Ports
cat << 'PORT_EOF' > "$SRC_MAIN_JAVA/domain/port/in/SendNotificationCommand.java"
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
PORT_EOF

cat << 'PORT_EOF' > "$SRC_MAIN_JAVA/domain/port/in/NotificationServicePort.java"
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
PORT_EOF

cat << 'PORT_EOF' > "$SRC_MAIN_JAVA/domain/port/out/NotificationRepositoryPort.java"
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
PORT_EOF

cat << 'PORT_EOF' > "$SRC_MAIN_JAVA/domain/port/out/NotificationTemplateRepositoryPort.java"
package com.fintech.notification.domain.port.out;

import com.fintech.notification.domain.model.NotificationTemplate;

import java.util.Optional;

public interface NotificationTemplateRepositoryPort {
    Optional<NotificationTemplate> findByName(String name);
}
PORT_EOF

cat << 'PORT_EOF' > "$SRC_MAIN_JAVA/domain/port/out/NotificationSenderPort.java"
package com.fintech.notification.domain.port.out;

import com.fintech.notification.domain.model.Notification;
import com.fintech.notification.domain.model.NotificationType;

public interface NotificationSenderPort {
    boolean send(Notification notification);
    NotificationType supports();
}
PORT_EOF

# 4. Domain Service
cat << 'SRV_EOF' > "$SRC_MAIN_JAVA/domain/service/NotificationServiceImpl.java"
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
SRV_EOF

# 5. Adapter Layer
cat << 'WEB_EOF' > "$SRC_MAIN_JAVA/adapter/in/web/SendNotificationRequest.java"
package com.fintech.notification.adapter.in.web;

import com.fintech.notification.domain.model.NotificationPriority;
import com.fintech.notification.domain.model.NotificationType;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Map;
import java.util.UUID;

@Data
public class SendNotificationRequest {
    @NotNull
    private UUID userId;
    @NotNull
    private NotificationType type;
    private String recipient;
    private String subject;
    private String body;
    private NotificationPriority priority;
    private String templateId;
    private Map<String, String> templateVariables;
}
WEB_EOF

cat << 'WEB_EOF' > "$SRC_MAIN_JAVA/adapter/in/web/NotificationResponse.java"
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
WEB_EOF

cat << 'WEB_EOF' > "$SRC_MAIN_JAVA/adapter/in/web/NotificationMapper.java"
package com.fintech.notification.adapter.in.web;

import com.fintech.notification.domain.model.Notification;
import com.fintech.notification.domain.port.in.SendNotificationCommand;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface NotificationMapper {
    SendNotificationCommand toCommand(SendNotificationRequest request);
    NotificationResponse toResponse(Notification notification);
}
WEB_EOF

cat << 'WEB_EOF' > "$SRC_MAIN_JAVA/adapter/in/web/NotificationController.java"
package com.fintech.notification.adapter.in.web;

import com.fintech.notification.domain.model.Notification;
import com.fintech.notification.domain.port.in.NotificationServicePort;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationServicePort notificationService;
    private final NotificationMapper mapper;

    @PostMapping
    public ResponseEntity<NotificationResponse> sendNotification(@Valid @RequestBody SendNotificationRequest request) {
        Notification notification = notificationService.sendNotification(mapper.toCommand(request));
        return ResponseEntity.ok(mapper.toResponse(notification));
    }

    @GetMapping("/{id}")
    public ResponseEntity<NotificationResponse> getNotification(@PathVariable UUID id) {
        Notification notification = notificationService.getById(id);
        return ResponseEntity.ok(mapper.toResponse(notification));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<Page<NotificationResponse>> listByUser(@PathVariable UUID userId, Pageable pageable) {
        Page<Notification> notifications = notificationService.listByUserId(userId, pageable);
        return ResponseEntity.ok(notifications.map(mapper::toResponse));
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<Void> markAsRead(@PathVariable UUID id) {
        notificationService.markAsRead(id);
        return ResponseEntity.ok().build();
    }

    @GetMapping
    public ResponseEntity<Page<NotificationResponse>> listAll(Pageable pageable) {
        Page<Notification> notifications = notificationService.listAll(pageable);
        return ResponseEntity.ok(notifications.map(mapper::toResponse));
    }

    @PostMapping("/retry")
    public ResponseEntity<Void> retryFailed() {
        notificationService.retryFailed();
        return ResponseEntity.ok().build();
    }
}
WEB_EOF

cat << 'KAFKA_EOF' > "$SRC_MAIN_JAVA/adapter/in/kafka/UserEventConsumer.java"
package com.fintech.notification.adapter.in.kafka;

import com.fintech.notification.domain.model.NotificationPriority;
import com.fintech.notification.domain.model.NotificationType;
import com.fintech.notification.domain.port.in.NotificationServicePort;
import com.fintech.notification.domain.port.in.SendNotificationCommand;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class UserEventConsumer {
    private final NotificationServicePort notificationService;

    @KafkaListener(topics = "user.created", groupId = "notification-service-group")
    public void consumeUserCreated(String message) {
        log.info("Received user.created event: {}", message);
        // Assuming simple parsing or DTO for demonstration
        // Extract userId and email from message (mocked here)
        UUID userId = UUID.randomUUID(); // should parse from message
        
        notificationService.sendNotification(SendNotificationCommand.builder()
                .userId(userId)
                .type(NotificationType.EMAIL)
                .recipient("user@example.com")
                .priority(NotificationPriority.NORMAL)
                .templateId("WELCOME_EMAIL")
                .templateVariables(Map.of("name", "New User"))
                .build());
    }
}
KAFKA_EOF

cat << 'KAFKA_EOF' > "$SRC_MAIN_JAVA/adapter/in/kafka/TransactionEventConsumer.java"
package com.fintech.notification.adapter.in.kafka;

import com.fintech.notification.domain.model.NotificationPriority;
import com.fintech.notification.domain.model.NotificationType;
import com.fintech.notification.domain.port.in.NotificationServicePort;
import com.fintech.notification.domain.port.in.SendNotificationCommand;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class TransactionEventConsumer {
    private final NotificationServicePort notificationService;

    @KafkaListener(topics = "transaction.completed", groupId = "notification-service-group")
    public void consumeTransactionCompleted(String message) {
        log.info("Received transaction.completed event: {}", message);
        notificationService.sendNotification(SendNotificationCommand.builder()
                .userId(UUID.randomUUID())
                .type(NotificationType.PUSH)
                .recipient("device-token")
                .priority(NotificationPriority.HIGH)
                .templateId("TRANSACTION_COMPLETED")
                .templateVariables(Map.of("amount", "100.00", "currency", "USD"))
                .build());
    }
}
KAFKA_EOF

cat << 'KAFKA_EOF' > "$SRC_MAIN_JAVA/adapter/in/kafka/PaymentEventConsumer.java"
package com.fintech.notification.adapter.in.kafka;

import com.fintech.notification.domain.model.NotificationPriority;
import com.fintech.notification.domain.model.NotificationType;
import com.fintech.notification.domain.port.in.NotificationServicePort;
import com.fintech.notification.domain.port.in.SendNotificationCommand;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentEventConsumer {
    private final NotificationServicePort notificationService;

    @KafkaListener(topics = "payment.processed", groupId = "notification-service-group")
    public void consumePaymentProcessed(String message) {
        log.info("Received payment.processed event: {}", message);
        notificationService.sendNotification(SendNotificationCommand.builder()
                .userId(UUID.randomUUID())
                .type(NotificationType.EMAIL)
                .recipient("user@example.com")
                .priority(NotificationPriority.NORMAL)
                .templateId("PAYMENT_RECEIPT")
                .templateVariables(Map.of("amount", "50.00", "transactionId", "TXN123"))
                .build());
    }
}
KAFKA_EOF

cat << 'SENDER_EOF' > "$SRC_MAIN_JAVA/adapter/out/sender/EmailNotificationSender.java"
package com.fintech.notification.adapter.out.sender;

import com.fintech.notification.domain.model.Notification;
import com.fintech.notification.domain.model.NotificationType;
import com.fintech.notification.domain.port.out.NotificationSenderPort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class EmailNotificationSender implements NotificationSenderPort {
    @Override
    public boolean send(Notification notification) {
        log.info("Sending EMAIL to {}: Subject: {}, Body: {}", notification.getRecipient(), notification.getSubject(), notification.getBody());
        // Mock success
        return true;
    }

    @Override
    public NotificationType supports() {
        return NotificationType.EMAIL;
    }
}
SENDER_EOF

cat << 'SENDER_EOF' > "$SRC_MAIN_JAVA/adapter/out/sender/SmsNotificationSender.java"
package com.fintech.notification.adapter.out.sender;

import com.fintech.notification.domain.model.Notification;
import com.fintech.notification.domain.model.NotificationType;
import com.fintech.notification.domain.port.out.NotificationSenderPort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class SmsNotificationSender implements NotificationSenderPort {
    @Override
    public boolean send(Notification notification) {
        log.info("Sending SMS to {}: Body: {}", notification.getRecipient(), notification.getBody());
        // Mock success
        return true;
    }

    @Override
    public NotificationType supports() {
        return NotificationType.SMS;
    }
}
SENDER_EOF

cat << 'SENDER_EOF' > "$SRC_MAIN_JAVA/adapter/out/sender/PushNotificationSender.java"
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
SENDER_EOF

cat << 'SENDER_EOF' > "$SRC_MAIN_JAVA/adapter/out/sender/NotificationSenderFactory.java"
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
SENDER_EOF

cat << 'PERSIST_EOF' > "$SRC_MAIN_JAVA/adapter/out/persistence/NotificationJpaRepository.java"
package com.fintech.notification.adapter.out.persistence;

import com.fintech.notification.domain.model.Notification;
import com.fintech.notification.domain.model.NotificationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface NotificationJpaRepository extends JpaRepository<Notification, UUID> {
    Page<Notification> findByUserId(UUID userId, Pageable pageable);
    List<Notification> findByStatus(NotificationStatus status);
}
PERSIST_EOF

cat << 'PERSIST_EOF' > "$SRC_MAIN_JAVA/adapter/out/persistence/NotificationTemplateJpaRepository.java"
package com.fintech.notification.adapter.out.persistence;

import com.fintech.notification.domain.model.NotificationTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface NotificationTemplateJpaRepository extends JpaRepository<NotificationTemplate, UUID> {
    Optional<NotificationTemplate> findByName(String name);
}
PERSIST_EOF

cat << 'PERSIST_EOF' > "$SRC_MAIN_JAVA/adapter/out/persistence/NotificationPersistenceAdapter.java"
package com.fintech.notification.adapter.out.persistence;

import com.fintech.notification.domain.model.Notification;
import com.fintech.notification.domain.model.NotificationStatus;
import com.fintech.notification.domain.port.out.NotificationRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class NotificationPersistenceAdapter implements NotificationRepositoryPort {

    private final NotificationJpaRepository repository;

    @Override
    public Notification save(Notification notification) {
        return repository.save(notification);
    }

    @Override
    public Optional<Notification> findById(UUID id) {
        return repository.findById(id);
    }

    @Override
    public Page<Notification> findByUserId(UUID userId, Pageable pageable) {
        return repository.findByUserId(userId, pageable);
    }

    @Override
    public Page<Notification> findAll(Pageable pageable) {
        return repository.findAll(pageable);
    }

    @Override
    public List<Notification> findByStatus(NotificationStatus status) {
        return repository.findByStatus(status);
    }
}
PERSIST_EOF

cat << 'PERSIST_EOF' > "$SRC_MAIN_JAVA/adapter/out/persistence/NotificationTemplatePersistenceAdapter.java"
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
PERSIST_EOF

# 6. Config
cat << 'CFG_EOF' > "$SRC_MAIN_JAVA/config/AsyncConfig.java"
package com.fintech.notification.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

@Configuration
public class AsyncConfig {

    @Bean(name = "notificationTaskExecutor")
    public Executor taskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(5);
        executor.setMaxPoolSize(10);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("NotifAsync-");
        executor.initialize();
        return executor;
    }
}
CFG_EOF

# 7. Application configs
cat << 'YML_EOF' > "$SRC_MAIN_RESOURCES/application.yml"
server:
  port: 8086

spring:
  application:
    name: notification-service
  datasource:
    url: jdbc:postgresql://${DB_HOST:localhost}:${DB_PORT:5432}/fintech_notification
    username: ${DB_USER:postgres}
    password: ${DB_PASS:postgres}
    driver-class-name: org.postgresql.Driver
  jpa:
    hibernate:
      ddl-auto: validate
    show-sql: false
  flyway:
    enabled: true
    baseline-on-migrate: true
  kafka:
    bootstrap-servers: ${KAFKA_BOOTSTRAP_SERVERS:localhost:9092}
    consumer:
      group-id: notification-service-group
      auto-offset-reset: earliest
      key-deserializer: org.apache.kafka.common.serialization.StringDeserializer
      value-deserializer: org.apache.kafka.common.serialization.StringDeserializer

management:
  endpoints:
    web:
      exposure:
        include: health,info,metrics
  endpoint:
    health:
      show-details: always
YML_EOF

cat << 'YML_EOF' > "$SRC_MAIN_RESOURCES/application-dev.yml"
spring:
  jpa:
    show-sql: true
logging:
  level:
    com.fintech: DEBUG
YML_EOF

cat << 'XML_EOF' > "$SRC_MAIN_RESOURCES/logback-spring.xml"
<?xml version="1.0" encoding="UTF-8"?>
<configuration>
    <include resource="org/springframework/boot/logging/logback/defaults.xml"/>
    <include resource="org/springframework/boot/logging/logback/console-appender.xml"/>
    <root level="INFO">
        <appender-ref ref="CONSOLE"/>
    </root>
    <logger name="com.fintech" level="DEBUG"/>
</configuration>
XML_EOF

# 8. Flyway Migrations
cat << 'SQL_EOF' > "$DB_MIGRATION/V1__create_notifications_table.sql"
CREATE TABLE notifications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL,
    type VARCHAR(10) NOT NULL,
    channel VARCHAR(50),
    recipient VARCHAR(255) NOT NULL,
    subject VARCHAR(500),
    body TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    failure_reason TEXT,
    sent_at TIMESTAMP WITH TIME ZONE,
    delivered_at TIMESTAMP WITH TIME ZONE,
    retry_count INT DEFAULT 0,
    max_retries INT DEFAULT 3,
    priority VARCHAR(10) NOT NULL DEFAULT 'NORMAL',
    template_id VARCHAR(100),
    template_variables JSONB,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    created_by VARCHAR(255),
    updated_by VARCHAR(255)
);
CREATE INDEX idx_notif_user ON notifications(user_id);
CREATE INDEX idx_notif_status ON notifications(status);
CREATE INDEX idx_notif_type ON notifications(type);
CREATE INDEX idx_notif_priority ON notifications(priority);
SQL_EOF

cat << 'SQL_EOF' > "$DB_MIGRATION/V2__create_notification_templates_table.sql"
CREATE TABLE notification_templates (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(100) NOT NULL UNIQUE,
    type VARCHAR(10) NOT NULL,
    subject VARCHAR(500),
    body TEXT NOT NULL,
    description VARCHAR(500),
    is_active BOOLEAN DEFAULT true,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    created_by VARCHAR(255),
    updated_by VARCHAR(255)
);
SQL_EOF

cat << 'SQL_EOF' > "$DB_MIGRATION/V3__seed_notification_templates.sql"
INSERT INTO notification_templates (name, type, subject, body, description) VALUES
('WELCOME_EMAIL', 'EMAIL', 'Welcome to Fintech Platform', 'Hello {{name}},\nWelcome to our platform!', 'Welcome email template'),
('TRANSACTION_COMPLETED', 'PUSH', 'Transaction Completed', 'Your transaction of {{amount}} {{currency}} has been completed.', 'Transaction success push notification'),
('PAYMENT_RECEIPT', 'EMAIL', 'Payment Receipt', 'Your payment of {{amount}} is successful. Txn ID: {{transactionId}}', 'Payment receipt email'),
('PASSWORD_RESET', 'EMAIL', 'Password Reset Request', 'Click here to reset your password: {{resetLink}}', 'Password reset email'),
('ACCOUNT_FROZEN', 'SMS', NULL, 'Your account has been temporarily frozen. Please contact support.', 'Account frozen SMS alert');
SQL_EOF

# 9. Dockerfile
cat << 'DOCKER_EOF' > "$BASE_DIR/Dockerfile"
FROM maven:3.9.5-eclipse-temurin-21 AS builder
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn clean package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=builder /app/target/*.jar app.jar
EXPOSE 8086
ENTRYPOINT ["java", "-jar", "app.jar"]
DOCKER_EOF

echo "All Notification Service files generated successfully!"
