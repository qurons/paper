-- FolioMind — initial schema (PostgreSQL)
-- Source of truth for the production/dev database. Tests use Hibernate auto-DDL on H2.
-- Maps to docs 12-DATABASE-DESIGN.md plus translation (25) and monetization (30) additions.

CREATE TABLE app_user (
    id                 UUID PRIMARY KEY,
    identity_subject   VARCHAR(255) NOT NULL UNIQUE,
    email_normalized   VARCHAR(320),
    status             VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE user_preference (
    user_id                  UUID PRIMARY KEY REFERENCES app_user(id) ON DELETE CASCADE,
    locale                   VARCHAR(35) NOT NULL DEFAULT 'en',
    timezone                 VARCHAR(64),
    notification_preferences JSONB,
    privacy_preferences      JSONB,
    updated_at               TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE consent_record (
    id             UUID PRIMARY KEY,
    user_id        UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    consent_type   VARCHAR(64) NOT NULL,
    policy_version VARCHAR(64) NOT NULL,
    granted        BOOLEAN NOT NULL,
    recorded_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    revoked_at     TIMESTAMPTZ
);
CREATE INDEX idx_consent_user_type ON consent_record(user_id, consent_type);

CREATE TABLE document (
    id                 UUID PRIMARY KEY,
    owner_user_id      UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    title              VARCHAR(512) NOT NULL,
    original_file_name VARCHAR(512) NOT NULL,
    mime_type          VARCHAR(128) NOT NULL,
    size_bytes         BIGINT NOT NULL,
    checksum_sha256    VARCHAR(64),
    object_key         VARCHAR(1024),
    object_version     VARCHAR(256),
    status             VARCHAR(32) NOT NULL,
    category           VARCHAR(32),
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    deleted_at         TIMESTAMPTZ
);
CREATE INDEX idx_document_owner_created ON document(owner_user_id, created_at DESC);
CREATE INDEX idx_document_owner_status ON document(owner_user_id, status);

CREATE TABLE document_page (
    id                 UUID PRIMARY KEY,
    document_id        UUID NOT NULL REFERENCES document(id) ON DELETE CASCADE,
    page_number        INT NOT NULL,
    extracted_text     TEXT,
    language_code      VARCHAR(35),
    ocr_confidence     NUMERIC(5,4),
    extraction_engine  VARCHAR(64),
    extraction_version VARCHAR(64),
    status             VARCHAR(32) NOT NULL,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (document_id, page_number)
);
-- Full-text index over extracted text (docs 12 §3). Search query must be owner-scoped.
CREATE INDEX idx_document_page_fts
    ON document_page USING GIN (to_tsvector('simple', coalesce(extracted_text, '')));

CREATE TABLE document_chunk (
    id           UUID PRIMARY KEY,
    document_id  UUID NOT NULL REFERENCES document(id) ON DELETE CASCADE,
    page_number  INT NOT NULL,
    chunk_index  INT NOT NULL,
    content      TEXT NOT NULL,
    token_count  INT,
    metadata     JSONB,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (document_id, chunk_index)
);
-- Vector column added only after a retrieval benchmark (docs 00 baseline). Kept out of MVP schema.

CREATE TABLE document_entity (
    id               UUID PRIMARY KEY,
    document_id      UUID NOT NULL REFERENCES document(id) ON DELETE CASCADE,
    entity_type      VARCHAR(64) NOT NULL,
    normalized_value VARCHAR(512),
    raw_value        TEXT,
    confidence       NUMERIC(5,4),
    page_number      INT,
    evidence_text    TEXT
);
CREATE INDEX idx_document_entity_doc ON document_entity(document_id, entity_type);

CREATE TABLE processing_job (
    id               UUID PRIMARY KEY,
    document_id      UUID REFERENCES document(id) ON DELETE CASCADE,
    job_type         VARCHAR(32) NOT NULL,
    status           VARCHAR(32) NOT NULL,
    attempts         INT NOT NULL DEFAULT 0,
    available_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    locked_until     TIMESTAMPTZ,
    last_error_code  VARCHAR(64),
    payload          JSONB,
    idempotency_key  VARCHAR(255),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_processing_job_status_available ON processing_job(status, available_at);
CREATE UNIQUE INDEX uq_processing_job_idempotency ON processing_job(idempotency_key)
    WHERE idempotency_key IS NOT NULL;

CREATE TABLE reminder (
    id              UUID PRIMARY KEY,
    owner_user_id   UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    document_id     UUID REFERENCES document(id) ON DELETE SET NULL,
    title           VARCHAR(512) NOT NULL,
    due_at          TIMESTAMPTZ NOT NULL,
    timezone        VARCHAR(64),
    status          VARCHAR(32) NOT NULL,
    user_confirmed  BOOLEAN NOT NULL DEFAULT false,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_reminder_owner_due ON reminder(owner_user_id, due_at);

CREATE TABLE ai_interaction (
    id                  UUID PRIMARY KEY,
    owner_user_id       UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    interaction_type    VARCHAR(32) NOT NULL,
    model_provider      VARCHAR(64),
    model_name          VARCHAR(128),
    prompt_version      VARCHAR(64),
    input_token_count   INT,
    output_token_count  INT,
    cost_estimate       NUMERIC(12,6),
    status              VARCHAR(32) NOT NULL,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);
-- Do not persist full sensitive prompt/context by default (docs 12).

CREATE TABLE subscription_product (
    id                UUID PRIMARY KEY,
    internal_product_id VARCHAR(64) NOT NULL UNIQUE,
    store             VARCHAR(32) NOT NULL,
    store_product_id  VARCHAR(128) NOT NULL,
    tier              VARCHAR(32) NOT NULL,
    billing_period    VARCHAR(32) NOT NULL,
    active            BOOLEAN NOT NULL DEFAULT true
);

CREATE TABLE subscription_entitlement (
    id                       UUID PRIMARY KEY,
    owner_user_id            UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    platform                 VARCHAR(32) NOT NULL,
    product_id               VARCHAR(64),
    tier                     VARCHAR(32) NOT NULL,
    status                   VARCHAR(32) NOT NULL,
    starts_at                TIMESTAMPTZ,
    valid_until              TIMESTAMPTZ,
    source_store             VARCHAR(32),
    external_transaction_ref VARCHAR(255),
    last_verified_at         TIMESTAMPTZ
);
CREATE INDEX idx_entitlement_owner ON subscription_entitlement(owner_user_id, status);

CREATE TABLE purchase_event (
    id                UUID PRIMARY KEY,
    provider_event_id VARCHAR(255),
    event_type        VARCHAR(64) NOT NULL,
    processed_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    idempotency_key   VARCHAR(255) NOT NULL UNIQUE,
    payload_reference VARCHAR(512)
);

CREATE TABLE ad_consent_state (
    user_id        UUID PRIMARY KEY REFERENCES app_user(id) ON DELETE CASCADE,
    region         VARCHAR(64),
    consent_status VARCHAR(32) NOT NULL,
    policy_version VARCHAR(64) NOT NULL,
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE translation_job (
    id                UUID PRIMARY KEY,
    owner_id          UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    source_document_id UUID NOT NULL REFERENCES document(id) ON DELETE CASCADE,
    source_version_id  VARCHAR(255),
    target_language    VARCHAR(35) NOT NULL,
    source_language    VARCHAR(35),
    mode               VARCHAR(32) NOT NULL,
    options_json       JSONB,
    status             VARCHAR(32) NOT NULL,
    progress           INT NOT NULL DEFAULT 0,
    error_code         VARCHAR(64),
    idempotency_key    VARCHAR(255),
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    completed_at       TIMESTAMPTZ
);
CREATE INDEX idx_translation_job_owner_status ON translation_job(owner_id, status);
CREATE UNIQUE INDEX uq_translation_job_idempotency ON translation_job(idempotency_key)
    WHERE idempotency_key IS NOT NULL;

CREATE TABLE translation_page (
    id                 UUID PRIMARY KEY,
    translation_job_id UUID NOT NULL REFERENCES translation_job(id) ON DELETE CASCADE,
    page_number        INT NOT NULL,
    fidelity_status    VARCHAR(32),
    warnings_json      JSONB,
    preview_object_key VARCHAR(1024),
    UNIQUE (translation_job_id, page_number)
);

CREATE TABLE translation_segment (
    id                 UUID PRIMARY KEY,
    translation_page_id UUID NOT NULL REFERENCES translation_page(id) ON DELETE CASCADE,
    source_segment_id  VARCHAR(128),
    source_text_ref    TEXT,
    translated_text_ref TEXT,
    confidence         NUMERIC(5,4),
    review_status      VARCHAR(32),
    bbox_json          JSONB,
    style_json         JSONB
);
CREATE INDEX idx_translation_segment_page ON translation_segment(translation_page_id);

CREATE TABLE translation_glossary (
    id                    UUID PRIMARY KEY,
    owner_id              UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    source_language       VARCHAR(35) NOT NULL,
    target_language       VARCHAR(35) NOT NULL,
    term                  VARCHAR(255) NOT NULL,
    preferred_translation VARCHAR(255) NOT NULL,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_glossary_owner_pair ON translation_glossary(owner_id, source_language, target_language);

CREATE TABLE derived_document (
    id                UUID PRIMARY KEY,
    source_document_id UUID NOT NULL REFERENCES document(id) ON DELETE CASCADE,
    translation_job_id UUID REFERENCES translation_job(id) ON DELETE SET NULL,
    object_key        VARCHAR(1024) NOT NULL,
    format            VARCHAR(32) NOT NULL,
    checksum          VARCHAR(64),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_derived_source ON derived_document(source_document_id);

-- Transactional outbox (SDD §4): reliable event publication.
CREATE TABLE outbox_event (
    id            UUID PRIMARY KEY,
    aggregate_type VARCHAR(64) NOT NULL,
    aggregate_id   UUID NOT NULL,
    event_type     VARCHAR(64) NOT NULL,
    payload        JSONB NOT NULL,
    occurred_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    published_at   TIMESTAMPTZ
);
CREATE INDEX idx_outbox_unpublished ON outbox_event(published_at) WHERE published_at IS NULL;
