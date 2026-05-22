CREATE TABLE recurring_events (
    id BIGSERIAL PRIMARY KEY,
    owner_id BIGINT NOT NULL,
    name VARCHAR(255) NOT NULL,
    event_type VARCHAR(50) NOT NULL,
    amount DECIMAL(19, 2) NOT NULL,
    frequency VARCHAR(20) NOT NULL,
    next_due_date DATE NOT NULL,
    end_date DATE,
    account_id BIGINT,
    loan_id BIGINT,
    asset_id BIGINT,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    notes VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_recurring_owner_id ON recurring_events(owner_id);
CREATE INDEX idx_recurring_status ON recurring_events(status);
CREATE INDEX idx_recurring_next_due ON recurring_events(next_due_date);
