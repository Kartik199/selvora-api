package com.selvora.domain.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * OutboxEvent entity - implements the Transactional Outbox pattern.
 *
 * When a domain event occurs, we:
 * 1. Save the aggregate (e.g., Transaction)
 * 2. Save the OutboxEvent in the SAME transaction
 * 3. Later, a background job publishes these events to EventBridge
 *
 * This ensures we NEVER lose events even if the system crashes.
 */
@Entity
@Table(name = "outbox_events", indexes = {
        @Index(name = "idx_published", columnList = "published"),
        @Index(name = "idx_aggregate", columnList = "aggregate_id, aggregate_type"),
        @Index(name = "idx_created", columnList = "created_at")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OutboxEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long aggregateId;                    // Entity ID

    @Column(nullable = false, length = 100)
    private String aggregateType;                // "TRANSACTION", "INVESTMENT", etc.

    @Column(nullable = false, length = 100)
    private String eventType;                    // "TRANSACTION_POSTED", etc.

    @Column(nullable = false, columnDefinition = "TEXT")
    private String payload;                      // JSON serialized event

    @Column(nullable = false)
    private Boolean published = false;           // Has this been published to EventBridge?

    private LocalDateTime publishedAt;           // When was it published?

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;             // When was this event created?
}