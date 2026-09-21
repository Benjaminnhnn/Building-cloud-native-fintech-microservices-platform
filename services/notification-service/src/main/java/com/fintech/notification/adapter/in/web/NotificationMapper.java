package com.fintech.notification.adapter.in.web;

import com.fintech.notification.domain.model.Notification;
import com.fintech.notification.domain.port.in.SendNotificationCommand;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface NotificationMapper {
    SendNotificationCommand toCommand(SendNotificationRequest request);
    NotificationResponse toResponse(Notification notification);
}
