-- FolioMind — archive + token revocation additions
-- Tests build schema from JPA entities (H2); this keeps the Postgres schema in sync.

ALTER TABLE document
    ADD COLUMN IF NOT EXISTS archived BOOLEAN NOT NULL DEFAULT false;

CREATE INDEX IF NOT EXISTS idx_document_owner_archived
    ON document(owner_user_id, archived, created_at DESC);

-- Server-side token denylist for logout/session revocation (JWT jti until natural expiry).
CREATE TABLE revoked_token (
    jti        VARCHAR(255) PRIMARY KEY,
    expires_at TIMESTAMPTZ NOT NULL,
    revoked_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_revoked_token_expires ON revoked_token(expires_at);
