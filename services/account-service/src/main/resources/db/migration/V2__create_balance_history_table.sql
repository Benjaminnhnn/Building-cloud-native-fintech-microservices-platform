CREATE TABLE balance_history (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    account_id UUID NOT NULL REFERENCES accounts(id),
    previous_balance NUMERIC(19,4) NOT NULL,
    new_balance NUMERIC(19,4) NOT NULL,
    change_amount NUMERIC(19,4) NOT NULL,
    operation_type VARCHAR(10) NOT NULL,
    reference_id VARCHAR(255),
    reference_type VARCHAR(50),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW()
);
CREATE INDEX idx_balance_history_account ON balance_history(account_id);
CREATE INDEX idx_balance_history_created ON balance_history(created_at);
