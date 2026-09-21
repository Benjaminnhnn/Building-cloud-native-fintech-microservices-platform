package com.fintech.payment.domain.port.out;

import com.fintech.payment.domain.event.DomainEvent;

public interface EventPublisherPort {
    void publish(DomainEvent event);
}
