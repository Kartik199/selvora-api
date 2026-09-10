package com.selvora.application.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.selvora.domain.outbox.OutboxEvent;
import com.selvora.domain.outbox.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class OutboxEventPublisher {

    private final OutboxEventRepository repository;
    private final ObjectMapper objectMapper;

    // Always persists a row, even when serialization fails, so a failure is visible in
    // outbox_events (queryable/alertable) instead of silently vanishing. The triggering
    // business write's transaction is never put at risk either way — this method never
    // throws.
    public void publish(Long ownerId, String aggregateType, Long aggregateId,
                        String eventType, Map<String, Object> payload) {
        OutboxEvent.OutboxEventBuilder event = OutboxEvent.builder()
                .ownerId(ownerId)
                .aggregateType(aggregateType)
                .aggregateId(aggregateId)
                .eventType(eventType);

        try {
            event.payload(objectMapper.writeValueAsString(payload))
                    .status(OutboxEvent.OutboxStatus.PENDING);
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize outbox payload for {} {}: {}", aggregateType, aggregateId, e.getMessage());
            event.payload("{}")
                    .status(OutboxEvent.OutboxStatus.FAILED)
                    .errorMessage("Payload serialization failed: " + e.getMessage());
        }

        OutboxEvent saved = repository.save(event.build());
        log.debug("Outbox event {}: {} for {} {}", saved.getStatus(), eventType, aggregateType, aggregateId);
    }
}
