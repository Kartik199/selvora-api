CREATE TABLE loans (
    id BIGSERIAL PRIMARY KEY,
    owner_id BIGINT NOT NULL,
    name VARCHAR(255) NOT NULL,
    loan_type VARCHAR(50) NOT NULL,
    principal DECIMAL(19, 2) NOT NULL,
    interest_rate DECIMAL(6, 4) NOT NULL,
    tenure_months INT NOT NULL,
    start_date DATE NOT NULL,
    emi_amount DECIMAL(19, 2) NOT NULL,
    account_id BIGINT,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    lender VARCHAR(255),
    notes VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_loan_owner_id ON loans(owner_id);
CREATE INDEX idx_loan_status ON loans(status);
CREATE INDEX idx_loan_type ON loans(loan_type);

CREATE TABLE loan_schedule (
    id BIGSERIAL PRIMARY KEY,
    loan_id BIGINT NOT NULL,
    installment_number INT NOT NULL,
    due_date DATE NOT NULL,
    emi_amount DECIMAL(19, 2) NOT NULL,
    principal_component DECIMAL(19, 2) NOT NULL,
    interest_component DECIMAL(19, 2) NOT NULL,
    opening_balance DECIMAL(19, 2) NOT NULL,
    closing_balance DECIMAL(19, 2) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    paid_date DATE,
    paid_amount DECIMAL(19, 2),
    transaction_id BIGINT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (loan_id) REFERENCES loans(id),
    CONSTRAINT loan_schedule_loan_installment_unique UNIQUE (loan_id, installment_number)
);

CREATE INDEX idx_schedule_loan_id ON loan_schedule(loan_id);
CREATE INDEX idx_schedule_due_date ON loan_schedule(due_date);
CREATE INDEX idx_schedule_status ON loan_schedule(status);
