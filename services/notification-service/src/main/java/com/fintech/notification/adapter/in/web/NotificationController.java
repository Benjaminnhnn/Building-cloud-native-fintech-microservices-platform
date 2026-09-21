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
