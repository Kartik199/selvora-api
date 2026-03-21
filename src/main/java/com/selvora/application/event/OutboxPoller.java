package com.selvora.application.event;

import com.selvora.domain.event.OutboxEvent;
import com.selvora.domain.event.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * OutboxPoller - Background job that publishes events from the outbox.
 *
 * This runs on a schedule (configurable via properties).
 * It finds all unpublished events and publishes them to EventBridge.
 *
 * If publishing fails, the event remains unpublished and will be
 * retried on the next poll cycle.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OutboxPoller {

    private final OutboxEventRepository outboxEventRepository;
    private final EventBridgePublisher eventBridgePublisher;

    @Value("${selvora.event.batch-size:10}")
    private int batchSize;

    @Value("${selvora.event.poll-interval:5000}")
    private long pollInterval;

    /**
     * Poll and publish events.
     * Runs every 5 seconds by default (configurable via application.yml)
     */
    @Scheduled(fixedDelayString = "${selvora.event.poll-interval:5000}")
    @Transactional
    public void pollAndPublish() {
        try {
            // Find unpublished events
            List<OutboxEvent> unpublishedEvents = outboxEventRepository
                    .findByPublishedFalseOrderByCreatedAtAsc();

            if (unpublishedEvents.isEmpty()) {
                return;  // Nothing to do
            }

            log.debug("Found {} unpublished events", unpublishedEvents.size());

            // Process in batches to avoid overwhelming the system
            int processCount = Math.min(batchSize, unpublishedEvents.size());

            for (int i = 0; i < processCount; i++) {
                OutboxEvent event = unpublishedEvents.get(i);

                try {
                    // Try to publish to EventBridge
                    eventBridgePublisher.publishEvent(event);

                    // Mark as published
                    event.setPublished(true);
                    event.setPublishedAt(LocalDateTime.now());
                    outboxEventRepository.save(event);

                    log.info("Event published to EventBridge: id={}, type={}",
                            event.getId(), event.getEventType());

                } catch (Exception e) {
                    log.error("Failed to publish event {} to EventBridge. Will retry.",
                            event.getId(), e);
                    // Don't mark as published - will retry next cycle
                }
            }

        } catch (Exception e) {
            log.error("Outbox polling failed", e);
            // Continue - will retry on next poll
        }
    }

    /**
     * Get count of unpublished events (for monitoring)
     */
    public int getUnpublishedEventCount() {
        return outboxEventRepository.countByPublishedFalse();
    }
}