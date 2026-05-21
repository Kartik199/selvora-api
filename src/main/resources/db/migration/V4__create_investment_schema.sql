CREATE TABLE assets (
    id BIGSERIAL PRIMARY KEY,
    owner_id BIGINT NOT NULL,
    name VARCHAR(255) NOT NULL,
    symbol VARCHAR(50),
    isin VARCHAR(20),
    type VARCHAR(50) NOT NULL,
    mf_scheme_code VARCHAR(20),
    description VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_asset_owner_id ON assets(owner_id);
CREATE INDEX idx_asset_type ON assets(type);

CREATE TABLE investment_lots (
    id BIGSERIAL PRIMARY KEY,
    owner_id BIGINT NOT NULL,
    asset_id BIGINT NOT NULL,
    lot_type VARCHAR(10) NOT NULL,
    units DECIMAL(19, 6) NOT NULL,
    cost_per_unit DECIMAL(19, 4) NOT NULL,
    acquisition_date DATE NOT NULL,
    transaction_id BIGINT,
    notes VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (asset_id) REFERENCES assets(id)
);

CREATE INDEX idx_lot_owner_id ON investment_lots(owner_id);
CREATE INDEX idx_lot_asset_id ON investment_lots(asset_id);
CREATE INDEX idx_lot_type ON investment_lots(lot_type);

CREATE TABLE price_history (
    id BIGSERIAL PRIMARY KEY,
    asset_id BIGINT NOT NULL,
    price_date DATE NOT NULL,
    price DECIMAL(19, 4) NOT NULL,
    source VARCHAR(50) NOT NULL DEFAULT 'MANUAL',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (asset_id) REFERENCES assets(id),
    CONSTRAINT price_history_asset_date_unique UNIQUE (asset_id, price_date)
);

CREATE INDEX idx_price_asset_id ON price_history(asset_id);
CREATE INDEX idx_price_date ON price_history(price_date);
