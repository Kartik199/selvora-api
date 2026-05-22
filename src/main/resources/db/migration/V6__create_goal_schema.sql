CREATE TABLE goals (
    id BIGSERIAL PRIMARY KEY,
    owner_id BIGINT NOT NULL,
    name VARCHAR(255) NOT NULL,
    category VARCHAR(50) NOT NULL,
    target_amount DECIMAL(19, 2) NOT NULL,
    target_date DATE,
    status VARCHAR(20) NOT NULL DEFAULT 'IN_PROGRESS',
    description VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_goal_owner_id ON goals(owner_id);
CREATE INDEX idx_goal_status ON goals(status);

CREATE TABLE goal_asset_links (
    id BIGSERIAL PRIMARY KEY,
    goal_id BIGINT NOT NULL,
    linked_type VARCHAR(10) NOT NULL,
    linked_id BIGINT NOT NULL,
    notes VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (goal_id) REFERENCES goals(id),
    CONSTRAINT goal_asset_link_unique UNIQUE (goal_id, linked_type, linked_id)
);

CREATE INDEX idx_goal_link_goal_id ON goal_asset_links(goal_id);
