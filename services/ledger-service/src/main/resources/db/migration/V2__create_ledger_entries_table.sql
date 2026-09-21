CREATE TABLE ledger_entries (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    journal_id UUID NOT NULL REFERENCES journals(id),
    account_id UUID NOT NULL,
    entry_type VARCHAR(10) NOT NULL,
    amount NUMERIC(19,4) NOT NULL CHECK (amount > 0),
    currency VARCHAR(3) NOT NULL DEFAULT 'VND',
    description TEXT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW()
);
CREATE INDEX idx_entry_journal ON ledger_entries(journal_id);
CREATE INDEX idx_entry_account ON ledger_entries(account_id);
CREATE INDEX idx_entry_type ON ledger_entries(entry_type);
CREATE INDEX idx_entry_created ON ledger_entries(created_at);
