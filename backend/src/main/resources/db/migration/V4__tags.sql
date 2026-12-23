-- FolioMind — tags/categories additions (FR-005)
-- Tests build schema from JPA entities (H2); this keeps the Postgres schema in sync.

CREATE TABLE tag (
    id            UUID PRIMARY KEY,
    owner_user_id UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    name          VARCHAR(64) NOT NULL,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);
-- Case-insensitive uniqueness per owner (expression index; not allowed as a table constraint).
CREATE UNIQUE INDEX IF NOT EXISTS uq_tag_owner_name ON tag(owner_user_id, lower(name));

CREATE TABLE document_tag (
    id          UUID PRIMARY KEY,
    document_id UUID NOT NULL REFERENCES document(id) ON DELETE CASCADE,
    tag_id      UUID NOT NULL REFERENCES tag(id) ON DELETE CASCADE,
    UNIQUE (document_id, tag_id)
);
CREATE INDEX idx_document_tag_tag ON document_tag(tag_id);
