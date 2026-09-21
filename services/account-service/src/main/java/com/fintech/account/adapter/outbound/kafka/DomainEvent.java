package com.fintech.account.adapter.outbound.kafka;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
public abstract class DomainEvent {
    private UUID eventId = UUID.randomUUID();
    private Instant timestamp = Instant.now();
    private String eventType = this.getClass().getSimpleName();
}
