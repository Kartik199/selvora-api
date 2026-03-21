package com.selvora.application.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.selvora.domain.event.LedgerEvent;
import com.selvora.domain.event.OutboxEvent;
import com.selvora.domain.event.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * EventPublisher - Publishes domain events to the outbox.
 * <p>
 * This is called from services when domain events occur.
 * The event is saved to the outbox table in the SAME transaction
 * as the domain aggregate (e.g., Transaction).
 * <p>
 * A separate background job (OutboxPoller) will later publish
 * these events to AWS EventBridge.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EventPublisher {

    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;

    /**
     * Publish an event to the outbox.
     * This is transactional - the event is only saved if the entire
     * service method succeeds.
     */
    @Transactional
    public void publish(LedgerEvent event) {
        try {
            // Serialize the event to JSON
            String payload = objectMapper.writeValueAsString(event);

            // Create outbox event
            OutboxEvent outboxEvent = OutboxEvent.builder()
                    .aggregateId(event.getAggregateId())
                    .aggregateType(event.getAggregateType())
                    .eventType(event.getEventType())
                    .payload(payload)
                    .published(false)
                    .build();

            // Save to database
            outboxEventRepository.save(outboxEvent);

            log.info("Event published to outbox: aggregateId={}, eventType={}",
                    event.getAggregateId(), event.getEventType());

        } catch (Exception e) {
            log.error("Failed to publish event to outbox", e);
            throw new RuntimeException("Event publishing failed", e);
        }
    }
}