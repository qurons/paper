-- FolioMind — idempotency records for mutation endpoints (SDD §4, docs 11 §5)
-- Stores the first response for a given Idempotency-Key so safe retries replay it instead of
-- creating duplicates. Tests build schema from JPA entities (H2); this keeps Postgres in sync.

CREATE TABLE idempotency_record (
    id            VARCHAR(512) PRIMARY KEY,   -- owner|method|path|key
    owner         VARCHAR(255) NOT NULL,
    method        VARCHAR(10)  NOT NULL,
    path          VARCHAR(512) NOT NULL,
    status        INT          NOT NULL,
    content_type  VARCHAR(128),
    body          TEXT,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_idempotency_created ON idempotency_record(created_at);
