CREATE TABLE journals (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    description TEXT,
    reference_id VARCHAR(100) UNIQUE NOT NULL,
    reference_type VARCHAR(30) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'POSTED',
    total_amount NUMERIC(19,4) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'VND',
    posted_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW()
);
CREATE INDEX idx_journal_reference ON journals(reference_id);
CREATE INDEX idx_journal_status ON journals(status);
CREATE INDEX idx_journal_posted ON journals(posted_at);
