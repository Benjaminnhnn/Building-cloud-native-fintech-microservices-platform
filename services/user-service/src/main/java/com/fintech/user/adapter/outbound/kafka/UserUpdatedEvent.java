package com.fintech.user.adapter.outbound.kafka;

import com.fintech.common.domain.event.DomainEvent;
import com.fintech.user.domain.model.User;
import lombok.Getter;

import java.util.UUID;

@Getter
public class UserUpdatedEvent extends DomainEvent {
    private final UUID userId;

    public UserUpdatedEvent(User user) {
        this.userId = user.getId();
    }
}
