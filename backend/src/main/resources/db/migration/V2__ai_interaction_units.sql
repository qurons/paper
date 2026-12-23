-- FolioMind — usage metering additions
-- Adds a generic unit counter to ai_interaction for quota enforcement (translation pages, etc.).
-- Tests build the schema from JPA entities (H2); this keeps the Postgres schema in sync.

ALTER TABLE ai_interaction
    ADD COLUMN IF NOT EXISTS units INT NOT NULL DEFAULT 1;

CREATE INDEX IF NOT EXISTS idx_ai_interaction_owner_type_time
    ON ai_interaction(owner_user_id, interaction_type, created_at DESC);
