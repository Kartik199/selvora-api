-- Phase 2: Create outbox table for Transactional Outbox Pattern
-- This table stores events temporarily until they're published to EventBridge

CREATE TABLE outbox_events (
    id BIGSERIAL PRIMARY KEY,
    aggregate_id BIGINT NOT NULL,
    aggregate_type VARCHAR(100) NOT NULL,
    event_type VARCHAR(100) NOT NULL,
    payload TEXT NOT NULL,
    published BOOLEAN NOT NULL DEFAULT false,
    published_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Index for finding unpublished events (most common query)
CREATE INDEX idx_published ON outbox_events(published);

-- Index for finding events by aggregate
CREATE INDEX idx_aggregate ON outbox_events(aggregate_id, aggregate_type);

-- Index for cleanup queries
CREATE INDEX idx_created ON outbox_events(created_at);

-- Add comment for documentation
COMMENT ON TABLE outbox_events IS 'Outbox table for transactional event publishing. Events are saved here atomically with the aggregate, then published asynchronously to EventBridge.';
COMMENT ON COLUMN outbox_events.published IS 'Whether this event has been published to EventBridge';