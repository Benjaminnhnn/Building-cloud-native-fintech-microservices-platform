package com.fintech.payment.adapter.out.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fintech.payment.domain.event.DomainEvent;
import com.fintech.payment.domain.event.PaymentFailedEvent;
import com.fintech.payment.domain.event.PaymentProcessedEvent;
import com.fintech.payment.domain.event.PaymentRefundedEvent;
import com.fintech.payment.domain.port.out.EventPublisherPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class KafkaEventPublisherAdapter implements EventPublisherPort {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Override
    public void publish(DomainEvent event) {
        try {
            String topic = topicFor(event);
            String payload = objectMapper.writeValueAsString(event);
            kafkaTemplate.send(topic, event.getEventId().toString(), payload);
            log.info("Published event {} to topic {}", event.getEventId(), topic);
        } catch (Exception e) {
            log.error("Failed to publish event", e);
        }
    }

    private String topicFor(DomainEvent event) {
        if (event instanceof PaymentProcessedEvent) return "payment.processed";
        if (event instanceof PaymentFailedEvent) return "payment.failed";
        if (event instanceof PaymentRefundedEvent) return "payment.refunded";
        throw new IllegalArgumentException("Unsupported payment event: " + event.getClass().getName());
    }
}
