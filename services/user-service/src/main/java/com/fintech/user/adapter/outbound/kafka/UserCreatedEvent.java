package com.fintech.user.adapter.outbound.kafka;

import com.fintech.common.domain.event.DomainEvent;
import com.fintech.user.domain.model.User;
import lombok.Getter;

import java.util.UUID;

@Getter
public class UserCreatedEvent extends DomainEvent {
    private final UUID userId;
    private final String email;
    private final String firstName;
    private final String lastName;

    public UserCreatedEvent(User user) {
        this.userId = user.getId();
        this.email = user.getEmail();
        this.firstName = user.getFirstName();
        this.lastName = user.getLastName();
    }
}
