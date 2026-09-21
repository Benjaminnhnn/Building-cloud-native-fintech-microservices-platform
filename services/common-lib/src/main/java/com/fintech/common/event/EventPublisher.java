package com.fintech.common.event;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
@RequiredArgsConstructor
public class EventPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void publish(String topic, String key, BaseEvent event) {
        try {
            log.debug("Publishing event to topic {}: {}", topic, event);
            kafkaTemplate.send(topic, key, event).get();
            log.info("Successfully published event ID {} to topic {}", event.getEventId(), topic);
        } catch (Exception e) {
            log.error("Failed to publish event ID {} to topic {}. Error: {}", event.getEventId(), topic, e.getMessage(), e);
            throw new RuntimeException("Failed to publish event to Kafka", e);
        }
    }

    public CompletableFuture<SendResult<String, Object>> publishAsync(String topic, String key, BaseEvent event) {
        log.debug("Publishing event async to topic {}: {}", topic, event);
        return kafkaTemplate.send(topic, key, event)
                .whenComplete((result, ex) -> {
                    if (ex == null) {
                        log.info("Successfully published async event ID {} to topic {}", event.getEventId(), topic);
                    } else {
                        log.error("Failed to publish async event ID {} to topic {}. Error: {}", event.getEventId(), topic, ex.getMessage(), ex);
                    }
                });
    }
}
