-- FolioMind — reminder notification delivery additions
-- reminder.notified_at + notification table. Tests build schema from JPA entities (H2);
-- this keeps the Postgres schema in sync.

ALTER TABLE reminder
    ADD COLUMN IF NOT EXISTS notified_at TIMESTAMPTZ;

CREATE TABLE notification (
    id                  UUID PRIMARY KEY,
    owner_user_id       UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    reminder_id         UUID REFERENCES reminder(id) ON DELETE SET NULL,
    channel             VARCHAR(32) NOT NULL,
    title               VARCHAR(512) NOT NULL,
    body                TEXT,
    deep_link           VARCHAR(512),
    status              VARCHAR(32) NOT NULL,
    provider_message_id VARCHAR(255),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    sent_at             TIMESTAMPTZ
);
CREATE INDEX idx_notification_owner_created ON notification(owner_user_id, created_at DESC);
