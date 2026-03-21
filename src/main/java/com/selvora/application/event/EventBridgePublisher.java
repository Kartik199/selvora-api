package com.selvora.application.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.selvora.domain.event.OutboxEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * EventBridgePublisher - Publishes events to AWS EventBridge.
 *
 * This is where events leave our application and go to AWS EventBridge,
 * where they can be consumed by other systems.
 *
 * For now, we have a local implementation that just logs.
 * In production, you would integrate with actual AWS EventBridge SDK.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EventBridgePublisher {

    private final ObjectMapper objectMapper;

    @Value("${aws.eventbridge.enabled:false}")
    private boolean eventbridgeEnabled;

    @Value("${aws.eventbridge.event-bus:default}")
    private String eventBus;

    @Value("${aws.region:ap-south-1}")
    private String awsRegion;

    /**
     * Publish event to EventBridge.
     *
     * This is where you would add actual AWS EventBridge integration.
     * For now, we just log it so you can test the outbox pattern.
     */
    public void publishEvent(OutboxEvent outboxEvent) {
        if (!eventbridgeEnabled) {
            log.debug("EventBridge disabled. Skipping publish of event: {}",
                    outboxEvent.getEventType());
            return;
        }

        try {
            log.info("Publishing event to EventBridge: type={}, eventBus={}, region={}",
                    outboxEvent.getEventType(), eventBus, awsRegion);

            // TODO: Add actual AWS EventBridge SDK call here
            // For now, just logging to show the infrastructure works

            // Example of what actual implementation would look like:
            // AmazonEventBridge client = ...;
            // PutEventsRequest request = new PutEventsRequest()
            //     .withEntries(new PutEventsRequestEntry()
            //         .withSource("selvora.ledger")
            //         .withDetailType(outboxEvent.getEventType())
            //         .withDetail(outboxEvent.getPayload())
            //         .withEventBusName(eventBus));
            // client.putEvents(request);

        } catch (Exception e) {
            log.error("Failed to publish event to EventBridge", e);
            throw new RuntimeException("EventBridge publishing failed", e);
        }
    }
}